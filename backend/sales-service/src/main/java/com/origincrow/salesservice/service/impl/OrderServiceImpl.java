package com.origincrow.salesservice.service.impl;

import com.origincrow.salesservice.client.CatalogClient;
import com.origincrow.salesservice.client.GarmentClient;
import com.origincrow.salesservice.client.GarmentStatusResponse;
import com.origincrow.salesservice.client.ProductInfo;
import com.origincrow.salesservice.config.OrderProperties;
import com.origincrow.salesservice.dto.CreateOrderRequest;
import com.origincrow.salesservice.dto.OrderItemResponse;
import com.origincrow.salesservice.dto.OrderResponse;
import com.origincrow.salesservice.dto.PayOrderRequest;
import com.origincrow.salesservice.dto.ShippingInfoRequest;
import com.origincrow.salesservice.dto.TrackingStepRequest;
import com.origincrow.salesservice.dto.UpdateOrderStatusRequest;
import com.origincrow.salesservice.entity.CustomerOrder;
import com.origincrow.salesservice.entity.OrderItem;
import com.origincrow.salesservice.entity.Sale;
import com.origincrow.salesservice.exception.BusinessException;
import com.origincrow.salesservice.exception.ResourceNotFoundException;
import com.origincrow.salesservice.exception.ServiceUnavailableException;
import com.origincrow.salesservice.repository.CustomerOrderRepository;
import com.origincrow.salesservice.repository.SaleRepository;
import com.origincrow.salesservice.service.interfaces.OrderService;
import com.origincrow.salesservice.service.order.Requester;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import static com.origincrow.salesservice.entity.OrderStates.ALL;
import static com.origincrow.salesservice.entity.OrderStates.CANCELADO;
import static com.origincrow.salesservice.entity.OrderStates.DIAS_PARA_RECLAMAR;
import static com.origincrow.salesservice.entity.OrderStates.ENTREGADO;
import static com.origincrow.salesservice.entity.OrderStates.ENVIADO;
import static com.origincrow.salesservice.entity.OrderStates.ITEM_LIBERADA;
import static com.origincrow.salesservice.entity.OrderStates.ITEM_RESERVADA;
import static com.origincrow.salesservice.entity.OrderStates.ITEM_REVISAR;
import static com.origincrow.salesservice.entity.OrderStates.ITEM_VENDIDA;
import static com.origincrow.salesservice.entity.OrderStates.PAGADO;
import static com.origincrow.salesservice.entity.OrderStates.PASOS_ENVIO;
import static com.origincrow.salesservice.entity.OrderStates.PENDIENTE_PAGO;
import static com.origincrow.salesservice.entity.OrderStates.RECLAMO_ABIERTO;
import static com.origincrow.salesservice.entity.OrderStates.RECLAMO_RESUELTO;

/**
 * Pedidos de la tienda online (compra en modo sandbox).
 *
 * Reglas principales:
 *  - Al crear el pedido cada prenda se reserva de forma atómica en garment-service:
 *    dos clientes no pueden comprar la misma prenda única.
 *  - El precio sale del catálogo, nunca de lo que envía el cliente.
 *  - Si no se paga a tiempo, la tarea programada cancela el pedido y libera las prendas.
 *  - Los cambios de estado del pedido son UPDATE condicionales: pagar y vencer al mismo
 *    tiempo no pueden ganar los dos.
 *  - Si garment-service no responde al confirmar o liberar, la prenda queda marcada como
 *    pendiente en el pedido y la tarea programada lo reintenta.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final Set<String> METODOS_PAGO = Set.of("TARJETA", "PSE", "NEQUI", "DAVIPLATA");
    private static final String PAGO_APROBADO = "APROBADO";
    private static final String PAGO_RECHAZADO = "RECHAZADO";
    private static final String PRODUCTO_ACTIVO = "ACTIVO";
    private static final String CANAL_ONLINE = "ONLINE";

    private final CustomerOrderRepository orderRepository;
    private final SaleRepository saleRepository;
    private final GarmentClient garmentClient;
    private final CatalogClient catalogClient;
    private final OrderProperties properties;
    private final Clock clock;

    // =====================================================================================
    // Crear
    // =====================================================================================

    @Override
    public OrderResponse createOrder(CreateOrderRequest request, Requester requester) {

        Long customerId = requireCustomer(requester);
        List<Long> garmentIds = request.garmentUnitIds();

        // El cupón se valida antes de reservar, para no apartar prendas con un código falso.
        String cupon = blankToNull(request.cupon());
        Integer porcentaje = null;
        if (cupon != null) {
            cupon = cupon.trim().toUpperCase(java.util.Locale.ROOT);
            porcentaje = properties.couponPercent(cupon);
            if (porcentaje == null) {
                throw new BusinessException("El código " + cupon + " no existe o ya venció");
            }
        }

        if (new HashSet<>(garmentIds).size() != garmentIds.size()) {
            throw new BusinessException("Una prenda aparece repetida en el pedido");
        }

        long pendientes = orderRepository.countByCustomerIdAndEstado(customerId, PENDIENTE_PAGO);

        if (pendientes >= properties.maxPendingPerCustomer()) {
            throw new BusinessException("Tienes " + pendientes + " pedidos sin pagar. "
                    + "Págalos o cancélalos antes de crear otro");
        }

        LocalDateTime now = now();
        CustomerOrder order = new CustomerOrder();

        order.setCustomerId(customerId);
        order.setEstado(PENDIENTE_PAGO);
        order.setNombreDestinatario(request.nombreDestinatario().trim());
        order.setTelefono(request.telefono().trim());
        order.setDireccionEnvio(request.direccionEnvio().trim());
        order.setCiudad(request.ciudad().trim());
        order.setNotas(blankToNull(request.notas()));
        order.setFechaCreacion(now);
        order.setFechaActualizacion(now);
        order.setFechaExpiracion(now.plusMinutes(properties.reservationMinutes()));
        order.setTotal(BigDecimal.ZERO);

        try {
            for (Long garmentId : garmentIds) {
                reserveInto(order, garmentId);
            }
        } catch (RuntimeException exception) {
            abandon(order, exception.getMessage());
            throw exception;
        }

        applyTotals(order, cupon, porcentaje);

        try {
            return mapToResponse(orderRepository.save(order));
        } catch (RuntimeException exception) {
            abandon(order, "no se pudo guardar el pedido");
            throw exception;
        }
    }

    /** Reserva una prenda y la agrega al pedido con el precio vigente del catálogo. */
    private void reserveInto(CustomerOrder order, Long garmentId) {

        GarmentStatusResponse garment = garmentClient.reserve(garmentId);

        // Se agrega apenas queda reservada, para que un error posterior la libere.
        OrderItem item = new OrderItem();
        item.setGarmentUnitId(garmentId);
        item.setProductId(garment.productId());
        item.setTalla(garment.talla());
        item.setColor(garment.color());
        item.setNumeroEdicion(garment.numeroEdicion());
        item.setEstadoReserva(ITEM_RESERVADA);
        order.addItem(item);

        if (garment.productId() == null) {
            throw new BusinessException("La prenda " + garmentId + " no tiene producto asociado");
        }

        ProductInfo product = catalogClient.getProduct(garment.productId());

        if (!PRODUCTO_ACTIVO.equalsIgnoreCase(product.estado())) {
            throw new BusinessException("El producto " + product.nombre() + " ya no está a la venta");
        }

        if (product.precio() == null || product.precio().signum() <= 0) {
            throw new BusinessException("El producto " + product.nombre() + " no tiene un precio válido");
        }

        item.setNombreProducto(product.nombre());
        item.setPrecioUnitario(product.precio());
    }

    /**
     * El pedido no se pudo completar: libera lo que alcanzó a reservar. Si había prendas
     * reservadas, deja el pedido guardado como CANCELADO para que la tarea programada
     * pueda reintentar la liberación si garment-service no respondió.
     */
    private void abandon(CustomerOrder order, String motivo) {

        if (order.getItems().isEmpty()) {
            return;
        }

        for (OrderItem item : order.getItems()) {
            if (item.getNombreProducto() == null) {
                item.setNombreProducto("Producto " + item.getProductId());
            }
            if (item.getPrecioUnitario() == null) {
                item.setPrecioUnitario(BigDecimal.ZERO);
            }
        }

        order.setEstado(CANCELADO);
        order.setTotal(sumItems(order));
        order.setMotivoCancelacion(truncate("No se pudo completar el pedido: " + motivo, 255));

        releaseItems(order);

        try {
            orderRepository.save(order);
        } catch (RuntimeException exception) {
            log.error("No se pudo guardar el pedido cancelado del cliente {}; prendas sin liberar: {}",
                    order.getCustomerId(), reservedGarmentIds(order), exception);
        }
    }

    // =====================================================================================
    // Consultar
    // =====================================================================================

    @Override
    public List<OrderResponse> getMyOrders(Requester requester) {
        return orderRepository.findByCustomerIdOrderByFechaCreacionDesc(requireCustomer(requester))
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<OrderResponse> getAllOrders(String estado) {

        if (estado == null || estado.isBlank()) {
            return orderRepository.findAllByOrderByFechaCreacionDesc()
                    .stream()
                    .map(this::mapToResponse)
                    .toList();
        }

        String filtro = normalize(estado);

        if (!ALL.contains(filtro)) {
            throw new BusinessException("Estado de pedido no válido: " + filtro);
        }

        return orderRepository.findByEstadoOrderByFechaCreacionDesc(filtro)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public OrderResponse getOrder(Long id, Requester requester) {
        return mapToResponse(loadVisible(id, requester));
    }

    // =====================================================================================
    // Pagar (sandbox)
    // =====================================================================================

    @Override
    public OrderResponse payOrder(Long id, PayOrderRequest request, Requester requester) {

        CustomerOrder order = load(id);

        // Solo el dueño paga su pedido. A los demás se les responde "no encontrado"
        // para no revelar que el pedido existe.
        if (!requester.owns(order.getCustomerId())) {
            throw new ResourceNotFoundException("Pedido no encontrado");
        }

        if (!properties.sandboxPayments()) {
            throw new BusinessException("Los pagos en línea todavía no están activos. Tus prendas siguen apartadas: "
                    + "escríbenos para terminar la compra.");
        }

        String metodo = normalize(request.metodoPago());
        String resultado = normalize(request.simularResultado());

        if (!METODOS_PAGO.contains(metodo)) {
            throw new BusinessException("Método de pago no válido: " + metodo
                    + ". Usa TARJETA, PSE, NEQUI o DAVIPLATA");
        }

        if (!PAGO_APROBADO.equals(resultado) && !PAGO_RECHAZADO.equals(resultado)) {
            throw new BusinessException("Resultado a simular no válido: " + resultado + ". Usa APROBADO o RECHAZADO");
        }

        requirePending(order);

        if (isExpired(order)) {
            cancelIfPending(order.getId(), "La reserva venció sin pago");
            throw new BusinessException("La reserva del pedido venció y las prendas se liberaron. Crea un pedido nuevo");
        }

        if (PAGO_RECHAZADO.equals(resultado)) {
            if (!cancelIfPending(order.getId(), "Pago rechazado por la pasarela (sandbox)")) {
                throw notPending(load(id));
            }
            CustomerOrder cancelled = load(id);
            cancelled.setMetodoPago(metodo);
            return mapToResponse(orderRepository.save(cancelled));
        }

        LocalDateTime now = now();

        if (orderRepository.changeStateIf(id, PENDIENTE_PAGO, PAGADO, now) == 0) {
            throw notPending(load(id));
        }

        CustomerOrder paid = load(id);
        paid.setMetodoPago(metodo);
        paid.setReferenciaPago("SANDBOX-" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 12).toUpperCase(Locale.ROOT));
        paid.setFechaPago(now);
        paid.setFechaActualizacion(now);

        confirmItems(paid);
        paid = orderRepository.save(paid);

        registerSales(paid);

        return mapToResponse(paid);
    }

    /** Cada prenda pagada queda también como una venta ONLINE, para los reportes. */
    private void registerSales(CustomerOrder order) {
        try {
            List<Sale> sales = order.getItems().stream()
                    .map(item -> {
                        Sale sale = new Sale();
                        sale.setGarmentUnitId(item.getGarmentUnitId());
                        sale.setCustomerId(order.getCustomerId());
                        sale.setCanalVenta(CANAL_ONLINE);
                        sale.setMetodoPago(order.getMetodoPago());
                        sale.setEstadoPago(PAGO_APROBADO);
                        sale.setTotal(item.getPrecioUnitario());
                        sale.setFechaVenta(order.getFechaPago());
                        sale.setObservacion("Pedido online #" + order.getId() + " - " + order.getReferenciaPago());
                        return sale;
                    })
                    .toList();

            saleRepository.saveAll(sales);
        } catch (RuntimeException exception) {
            log.error("El pedido {} quedó pagado pero no se pudieron registrar sus ventas", order.getId(), exception);
        }
    }

    // =====================================================================================
    // Cancelar
    // =====================================================================================

    @Override
    public OrderResponse cancelOrder(Long id, String motivo, Requester requester) {

        CustomerOrder order = loadVisible(id, requester);
        requirePending(order);

        String razon = requester.isStaff() ? "Cancelado por el personal" : "Cancelado por el cliente";

        if (motivo != null && !motivo.isBlank()) {
            razon = razon + ": " + motivo.trim();
        }

        if (!cancelIfPending(id, truncate(razon, 255))) {
            throw notPending(load(id));
        }

        return mapToResponse(load(id));
    }

    static final String CLIENTE_ELIMINADO = "Cliente eliminado";
    static final String DATO_ELIMINADO = "Dato eliminado por solicitud del titular";

    @Override
    public int anonymizeCustomer(Long customerId) {

        if (customerId == null) {
            throw new BusinessException("Falta el cliente");
        }

        List<CustomerOrder> pedidos = orderRepository.findByCustomerIdOrderByFechaCreacionDesc(customerId);

        boolean enCamino = pedidos.stream().anyMatch(o -> PAGADO.equals(o.getEstado()) || ENVIADO.equals(o.getEstado()));
        if (enCamino) {
            throw new BusinessException("Tienes pedidos pagados que aún no recibes. Podrás eliminar tu cuenta cuando lleguen.");
        }

        for (CustomerOrder o : pedidos) {
            if (PENDIENTE_PAGO.equals(o.getEstado())) {
                cancelIfPending(o.getId(), "Cancelado: el cliente eliminó su cuenta");
            }
        }

        LocalDateTime ahora = now();
        for (CustomerOrder o : orderRepository.findByCustomerIdOrderByFechaCreacionDesc(customerId)) {
            o.setNombreDestinatario(CLIENTE_ELIMINADO);
            o.setTelefono("-");
            o.setDireccionEnvio(DATO_ELIMINADO);
            o.setNotas(null);
            o.setNotaEnvio(null);
            o.setReclamoMotivo(null);
            o.setReclamoRespuesta(null);
            o.setFechaActualizacion(ahora);
            orderRepository.save(o);
        }

        log.info("Datos de contacto eliminados de {} pedidos del cliente {}", pedidos.size(), customerId);
        return pedidos.size();
    }

    /**
     * Cancela el pedido solo si sigue PENDIENTE_PAGO y libera sus prendas.
     * Devuelve false si otro proceso ya lo pagó o lo canceló.
     */
    private boolean cancelIfPending(Long id, String motivo) {

        LocalDateTime now = now();

        if (orderRepository.changeStateIf(id, PENDIENTE_PAGO, CANCELADO, now) == 0) {
            return false;
        }

        CustomerOrder cancelled = load(id);
        cancelled.setMotivoCancelacion(motivo);
        cancelled.setFechaActualizacion(now);

        releaseItems(cancelled);
        orderRepository.save(cancelled);

        return true;
    }

    // =====================================================================================
    // Envío (personal)
    // =====================================================================================

    @Override
    public OrderResponse updateShippingStatus(Long id, UpdateOrderStatusRequest request) {

        String nuevo = normalize(request.estado());
        CustomerOrder order = load(id);
        LocalDateTime now = now();

        if (ENVIADO.equals(nuevo)) {
            requireState(order, PAGADO, ENVIADO);

            if (hasPendingItems(order)) {
                throw new BusinessException("Hay prendas del pedido que aún no se confirmaron como vendidas; "
                        + "espera unos minutos e inténtalo de nuevo");
            }

            claim(order, PAGADO, ENVIADO, now);

            CustomerOrder shipped = load(id);
            shipped.setNumeroGuia(blankToNull(request.numeroGuia()));
            shipped.setTransportadora(blankToNull(request.transportadora()));
            shipped.setFechaEnvio(now);
            shipped.setFechaActualizacion(now);
            return mapToResponse(orderRepository.save(shipped));
        }

        if (ENTREGADO.equals(nuevo)) {
            requireState(order, ENVIADO, ENTREGADO);
            claim(order, ENVIADO, ENTREGADO, now);

            CustomerOrder delivered = load(id);
            delivered.setFechaEntrega(now);
            delivered.setFechaActualizacion(now);

            for (OrderItem item : delivered.getItems()) {
                if (ITEM_VENDIDA.equals(item.getEstadoReserva())) {
                    try {
                        garmentClient.markDelivered(item.getGarmentUnitId());
                    } catch (RuntimeException exception) {
                        log.warn("Pedido {}: no se pudo marcar la prenda {} como ENTREGADA ({})",
                                id, item.getGarmentUnitId(), exception.getMessage());
                    }
                }
            }

            return mapToResponse(orderRepository.save(delivered));
        }

        throw new BusinessException("Estado no válido para el envío: " + nuevo + ". Usa ENVIADO o ENTREGADO");
    }

    // =====================================================================================
    // Seguimiento del envío y reclamo "no me llegó"
    // =====================================================================================

    @Override
    public OrderResponse markTrackingStep(Long id, TrackingStepRequest request) {
        String paso = normalize(request.paso());
        int indice = PASOS_ENVIO.indexOf(paso);
        if (indice < 0) {
            throw new BusinessException("Paso no válido: " + paso + ". Usa " + String.join(", ", PASOS_ENVIO));
        }

        CustomerOrder order = load(id);
        if (!ENVIADO.equals(order.getEstado())) {
            throw new BusinessException("Solo se marcan pasos del envío en un pedido ENVIADO (estado actual: "
                    + order.getEstado() + ")");
        }

        // marcar un paso completa también los anteriores que el equipo no alcanzó a marcar
        LocalDateTime now = now();
        if (order.getFechaRecogido() == null) order.setFechaRecogido(now);
        if (indice >= 1 && order.getFechaEnCamino() == null) order.setFechaEnCamino(now);
        if (indice >= 2 && order.getFechaEnCiudad() == null) order.setFechaEnCiudad(now);
        if (indice >= 3 && order.getFechaEnReparto() == null) order.setFechaEnReparto(now);
        order.setNotaEnvio(truncate(blankToNull(request.nota()), 200));
        order.setFechaActualizacion(now);
        return mapToResponse(orderRepository.save(order));
    }

    @Override
    public OrderResponse updateShippingInfo(Long id, ShippingInfoRequest request) {
        CustomerOrder order = load(id);
        if (!ENVIADO.equals(order.getEstado()) && !ENTREGADO.equals(order.getEstado())) {
            throw new BusinessException("La guía se registra en un pedido ENVIADO o ENTREGADO (estado actual: "
                    + order.getEstado() + ")");
        }
        order.setTransportadora(normalize(request.transportadora()));
        order.setNumeroGuia(blankToNull(request.numeroGuia()));
        order.setFechaActualizacion(now());
        return mapToResponse(orderRepository.save(order));
    }

    @Override
    public OrderResponse reportNotReceived(Long id, String motivo, Requester requester) {
        CustomerOrder order = load(id);
        // solo el dueño; a los demás, "no encontrado" para no revelar que el pedido existe
        if (!requester.owns(order.getCustomerId())) {
            throw new ResourceNotFoundException("Pedido no encontrado");
        }
        if (!ENTREGADO.equals(order.getEstado())) {
            throw new BusinessException("Solo puedes avisar esto en un pedido que figura como entregado");
        }
        if (RECLAMO_ABIERTO.equals(order.getReclamoEstado())) {
            throw new BusinessException("Ya nos avisaste y lo estamos revisando. Te respondemos aquí mismo.");
        }
        if (!dentroDelPlazo(order)) {
            throw new BusinessException("Pasaron más de " + DIAS_PARA_RECLAMAR
                    + " días desde la entrega. Escríbenos por WhatsApp y lo revisamos.");
        }

        LocalDateTime now = now();
        order.setReclamoEstado(RECLAMO_ABIERTO);
        order.setReclamoMotivo(truncate(motivo.trim(), 500));
        order.setFechaReclamo(now);
        order.setReclamoRespuesta(null);
        order.setFechaReclamoResuelto(null);
        order.setFechaActualizacion(now);
        log.info("Pedido {}: el cliente avisa que no lo recibió", id);
        return mapToResponse(orderRepository.save(order));
    }

    @Override
    public OrderResponse resolveNotReceived(Long id, String respuesta) {
        CustomerOrder order = load(id);
        if (!RECLAMO_ABIERTO.equals(order.getReclamoEstado())) {
            throw new BusinessException("Este pedido no tiene un aviso de \"no me llegó\" pendiente");
        }
        LocalDateTime now = now();
        order.setReclamoEstado(RECLAMO_RESUELTO);
        order.setReclamoRespuesta(truncate(respuesta.trim(), 500));
        order.setFechaReclamoResuelto(now);
        order.setFechaActualizacion(now);
        return mapToResponse(orderRepository.save(order));
    }

    /** El aviso de "no me llegó" se acepta hasta DIAS_PARA_RECLAMAR días después de la entrega. */
    private boolean dentroDelPlazo(CustomerOrder order) {
        return order.getFechaEntrega() != null
                && !now().isAfter(order.getFechaEntrega().plusDays(DIAS_PARA_RECLAMAR));
    }

    private void requireState(CustomerOrder order, String requerido, String destino) {
        if (!requerido.equals(order.getEstado())) {
            throw new BusinessException("Solo un pedido " + requerido + " se puede marcar como " + destino
                    + " (estado actual: " + order.getEstado() + ")");
        }
    }

    private void claim(CustomerOrder order, String actual, String nuevo, LocalDateTime now) {
        if (orderRepository.changeStateIf(order.getId(), actual, nuevo, now) == 0) {
            CustomerOrder current = load(order.getId());
            throw new BusinessException("No se puede pasar el pedido a " + nuevo
                    + " (estado actual: " + current.getEstado() + ")");
        }
    }

    // =====================================================================================
    // Tareas programadas
    // =====================================================================================

    @Override
    public int expireOverdueOrders() {

        int cancelados = 0;

        for (CustomerOrder order : orderRepository.findByEstadoAndFechaExpiracionBefore(PENDIENTE_PAGO, now())) {
            try {
                if (cancelIfPending(order.getId(), "La reserva venció sin pago")) {
                    cancelados++;
                }
            } catch (RuntimeException exception) {
                log.error("No se pudo vencer el pedido {}", order.getId(), exception);
            }
        }

        return cancelados;
    }

    @Override
    public int retryPendingReservations() {

        int revisados = 0;

        for (CustomerOrder order : orderRepository.findWithPendingItems(List.of(CANCELADO), ITEM_RESERVADA)) {
            releaseItems(order);
            orderRepository.save(order);
            revisados++;
        }

        for (CustomerOrder order : orderRepository.findWithPendingItems(List.of(PAGADO, ENVIADO, ENTREGADO), ITEM_RESERVADA)) {
            confirmItems(order);
            orderRepository.save(order);
            revisados++;
        }

        return revisados;
    }

    // =====================================================================================
    // Prendas del pedido en garment-service
    // =====================================================================================

    /** RESERVADA -> LIBERADA. Si garment-service no responde, queda RESERVADA para reintentar. */
    private void releaseItems(CustomerOrder order) {
        for (OrderItem item : order.getItems()) {
            if (!ITEM_RESERVADA.equals(item.getEstadoReserva())) {
                continue;
            }
            try {
                garmentClient.releaseReservation(item.getGarmentUnitId());
                item.setEstadoReserva(ITEM_LIBERADA);
            } catch (ServiceUnavailableException exception) {
                log.warn("Pedido {}: garment-service no respondió al liberar la prenda {}; se reintentará",
                        order.getId(), item.getGarmentUnitId());
            } catch (BusinessException | ResourceNotFoundException exception) {
                // La prenda ya no estaba reservada: no hay nada que liberar.
                log.warn("Pedido {}: la prenda {} ya no estaba reservada ({})",
                        order.getId(), item.getGarmentUnitId(), exception.getMessage());
                item.setEstadoReserva(ITEM_LIBERADA);
            }
        }
    }

    /** RESERVADA -> VENDIDA. Si garment-service no responde, queda RESERVADA para reintentar. */
    private void confirmItems(CustomerOrder order) {
        for (OrderItem item : order.getItems()) {
            if (!ITEM_RESERVADA.equals(item.getEstadoReserva())) {
                continue;
            }
            try {
                garmentClient.confirmReservation(item.getGarmentUnitId());
                item.setEstadoReserva(ITEM_VENDIDA);
            } catch (ServiceUnavailableException exception) {
                log.warn("Pedido {}: garment-service no respondió al confirmar la prenda {}; se reintentará",
                        order.getId(), item.getGarmentUnitId());
            } catch (BusinessException | ResourceNotFoundException exception) {
                log.error("Pedido {} pagado: garment-service rechazó confirmar la prenda {} ({}). Requiere revisión",
                        order.getId(), item.getGarmentUnitId(), exception.getMessage());
                item.setEstadoReserva(ITEM_REVISAR);
            }
        }
    }

    private boolean hasPendingItems(CustomerOrder order) {
        return order.getItems().stream().anyMatch(item -> ITEM_RESERVADA.equals(item.getEstadoReserva()));
    }

    private List<Long> reservedGarmentIds(CustomerOrder order) {
        return order.getItems().stream()
                .filter(item -> ITEM_RESERVADA.equals(item.getEstadoReserva()))
                .map(OrderItem::getGarmentUnitId)
                .toList();
    }

    // =====================================================================================
    // Utilidades
    // =====================================================================================

    private CustomerOrder load(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado"));
    }

    /** El personal ve cualquier pedido; un cliente solo los suyos. */
    private CustomerOrder loadVisible(Long id, Requester requester) {
        CustomerOrder order = load(id);

        if (!requester.isStaff() && !requester.owns(order.getCustomerId())) {
            throw new ResourceNotFoundException("Pedido no encontrado");
        }

        return order;
    }

    private Long requireCustomer(Requester requester) {
        if (requester == null || requester.userId() == null) {
            throw new BusinessException("No se pudo identificar al usuario. Inicia sesión de nuevo");
        }
        return requester.userId();
    }

    private void requirePending(CustomerOrder order) {
        if (!PENDIENTE_PAGO.equals(order.getEstado())) {
            throw notPending(order);
        }
    }

    private BusinessException notPending(CustomerOrder order) {
        return new BusinessException("El pedido no está pendiente de pago (estado: " + order.getEstado() + ")");
    }

    private boolean isExpired(CustomerOrder order) {
        return !now().isBefore(order.getFechaExpiracion());
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    /** total = subtotal - descuento del cupón + envío (gratis desde el mínimo configurado). */
    private void applyTotals(CustomerOrder order, String cupon, Integer porcentaje) {
        BigDecimal subtotal = sumItems(order);
        BigDecimal descuento = porcentaje == null ? BigDecimal.ZERO
                : subtotal.multiply(BigDecimal.valueOf(porcentaje))
                        .divide(BigDecimal.valueOf(100), 0, java.math.RoundingMode.HALF_UP);
        BigDecimal envio = subtotal.compareTo(BigDecimal.valueOf(properties.freeShippingFrom())) >= 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(properties.shippingCost());

        order.setSubtotal(subtotal);
        order.setDescuento(descuento);
        order.setEnvio(envio);
        order.setCupon(porcentaje == null ? null : cupon);
        order.setTotal(subtotal.subtract(descuento).add(envio));
    }

    private static BigDecimal sumItems(CustomerOrder order) {
        return order.getItems().stream()
                .map(OrderItem::getPrecioUnitario)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }

    private OrderResponse mapToResponse(CustomerOrder order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getGarmentUnitId(),
                        item.getProductId(),
                        item.getNombreProducto(),
                        item.getTalla(),
                        item.getColor(),
                        item.getNumeroEdicion(),
                        item.getPrecioUnitario(),
                        item.getEstadoReserva()
                ))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getEstado(),
                order.getTotal(),
                order.getNombreDestinatario(),
                order.getTelefono(),
                order.getDireccionEnvio(),
                order.getCiudad(),
                order.getNotas(),
                order.getMetodoPago(),
                order.getReferenciaPago(),
                order.getMotivoCancelacion(),
                order.getNumeroGuia(),
                order.getTransportadora(),
                order.getFechaCreacion(),
                order.getFechaExpiracion(),
                order.getFechaPago(),
                order.getFechaEnvio(),
                order.getFechaEntrega(),
                items,
                order.getSubtotal() == null ? order.getTotal() : order.getSubtotal(),
                order.getDescuento() == null ? java.math.BigDecimal.ZERO : order.getDescuento(),
                order.getEnvio() == null ? java.math.BigDecimal.ZERO : order.getEnvio(),
                order.getCupon(),
                PENDIENTE_PAGO.equals(order.getEstado()) && order.getFechaExpiracion() != null
                        ? Math.max(0, java.time.Duration.between(now(), order.getFechaExpiracion()).getSeconds())
                        : null,
                order.getFechaRecogido(),
                order.getFechaEnCamino(),
                order.getFechaEnCiudad(),
                order.getFechaEnReparto(),
                order.getNotaEnvio(),
                order.getReclamoEstado(),
                order.getReclamoMotivo(),
                order.getFechaReclamo(),
                order.getReclamoRespuesta(),
                order.getFechaReclamoResuelto(),
                ENTREGADO.equals(order.getEstado()) && !RECLAMO_ABIERTO.equals(order.getReclamoEstado()) && dentroDelPlazo(order)
        );
    }
}

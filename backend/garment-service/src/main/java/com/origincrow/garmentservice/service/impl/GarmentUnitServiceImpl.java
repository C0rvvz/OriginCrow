package com.origincrow.garmentservice.service.impl;

import com.origincrow.garmentservice.dto.GarmentUnitRequest;
import com.origincrow.garmentservice.dto.GarmentUnitResponse;
import com.origincrow.garmentservice.dto.GarmentUnitUpdateRequest;
import com.origincrow.garmentservice.entity.GarmentUnit;
import com.origincrow.garmentservice.exception.BusinessException;
import com.origincrow.garmentservice.exception.ResourceNotFoundException;
import com.origincrow.garmentservice.repository.GarmentUnitRepository;
import com.origincrow.garmentservice.service.GarmentStateRules;
import com.origincrow.garmentservice.service.GarmentStates;
import com.origincrow.garmentservice.service.interfaces.GarmentUnitService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class GarmentUnitServiceImpl implements GarmentUnitService {

    /** Ubicaciones desde las que se puede vender (y reservar) una prenda en la tienda online. */
    private static final List<String> ONLINE_LOCATIONS = List.of(GarmentStates.BODEGA, GarmentStates.VENTA_ONLINE);

    private final GarmentUnitRepository garmentUnitRepository;

    @Override
    public GarmentUnitResponse createGarmentUnit(GarmentUnitRequest request) {
        validateCreateRequest(request);

        if (garmentUnitRepository.existsByCollectionIdAndNumeroEdicion(
                request.getCollectionId(),
                request.getNumeroEdicion()
        )) {
            throw new BusinessException("Ya existe una prenda con ese número de edición en la colección");
        }

        LocalDateTime now = LocalDateTime.now(ZoneId.systemDefault());

        String ubicacionInicial = request.getUbicacionActual();

        if (ubicacionInicial == null || ubicacionInicial.isBlank()) {
            ubicacionInicial = GarmentStates.PRODUCCION;
        }

        ubicacionInicial = ubicacionInicial.trim().toUpperCase(Locale.ROOT);

        if (!GarmentStates.LOCATIONS.contains(ubicacionInicial)) {
            throw new BusinessException("Ubicación no válida: " + ubicacionInicial);
        }

        GarmentUnit garmentUnit = new GarmentUnit();

        garmentUnit.setProductId(request.getProductId());
        garmentUnit.setCollectionId(request.getCollectionId());
        garmentUnit.setDesignId(request.getDesignId());
        garmentUnit.setProductionBatchId(request.getProductionBatchId());
        garmentUnit.setNumeroEdicion(request.getNumeroEdicion());
        garmentUnit.setTalla(request.getTalla());
        garmentUnit.setColor(request.getColor());
        garmentUnit.setUbicacionActual(ubicacionInicial);
        garmentUnit.setEstadoProduccion(GarmentStates.CREADA);
        garmentUnit.setEstadoComercial(GarmentStates.NO_DISPONIBLE);
        garmentUnit.setFechaCreacion(now);
        garmentUnit.setFechaActualizacion(now);

        GarmentUnit savedGarmentUnit = garmentUnitRepository.save(garmentUnit);

        return mapToResponse(savedGarmentUnit);
    }

    @Override
    public List<GarmentUnitResponse> getAllGarmentUnits() {
        return garmentUnitRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public GarmentUnitResponse getGarmentUnitById(Long id) {
        GarmentUnit garmentUnit = garmentUnitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prenda no encontrada"));

        return mapToResponse(garmentUnit);
    }

    @Override
    public List<GarmentUnitResponse> getGarmentUnitsByProduct(Long productId) {
        return garmentUnitRepository.findByProductId(productId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<GarmentUnitResponse> getGarmentUnitsByCollection(Long collectionId) {
        return garmentUnitRepository.findByCollectionId(collectionId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<GarmentUnitResponse> getGarmentUnitsByDesign(Long designId) {
        return garmentUnitRepository.findByDesignId(designId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<GarmentUnitResponse> getGarmentUnitsByProductionBatchId(Long productionBatchId) {
        return garmentUnitRepository.findByProductionBatchId(productionBatchId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<GarmentUnitResponse> getGarmentUnitsByEstadoComercial(String estadoComercial) {
        return garmentUnitRepository.findByEstadoComercial(estadoComercial)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<GarmentUnitResponse> getGarmentUnitsByEstadoProduccion(String estadoProduccion) {
        return garmentUnitRepository.findByEstadoProduccion(estadoProduccion)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public GarmentUnitResponse updateGarmentUnitStatus(Long id, GarmentUnitUpdateRequest request) {

        GarmentUnit garmentUnit = garmentUnitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prenda no encontrada"));

        GarmentStateRules.Target target = GarmentStateRules.resolve(
                garmentUnit.getEstadoProduccion(),
                garmentUnit.getEstadoComercial(),
                garmentUnit.getUbicacionActual(),
                request.getEstadoProduccion(),
                request.getEstadoComercial(),
                request.getUbicacionActual()
        );

        garmentUnit.setEstadoProduccion(target.estadoProduccion());
        garmentUnit.setEstadoComercial(target.estadoComercial());
        garmentUnit.setUbicacionActual(target.ubicacionActual());
        garmentUnit.setFechaActualizacion(LocalDateTime.now(ZoneId.systemDefault()));

        GarmentUnit updatedGarmentUnit = garmentUnitRepository.save(garmentUnit);

        return mapToResponse(updatedGarmentUnit);
    }

    @Override
    @Transactional
    public GarmentUnitResponse markAsSold(Long id, String canalVenta) {

        GarmentUnit garmentUnit = garmentUnitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prenda no encontrada"));

        String canal = normalize(canalVenta);
        List<String> ubicacionesPermitidas = allowedLocationsForChannel(canal);
        LocalDateTime now = LocalDateTime.now(ZoneId.systemDefault());

        int updated = garmentUnitRepository.markAsSoldIfAvailable(id, ubicacionesPermitidas, now);

        if (updated == 0) {
            throw new BusinessException(explainWhyNotSellable(garmentUnit, canal));
        }

        GarmentUnit soldGarmentUnit = garmentUnitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prenda no encontrada"));

        if (GarmentStates.CANAL_TIENDA_FISICA.equals(canal)) {
            // En tienda física el cliente se lleva la prenda en el momento.
            soldGarmentUnit.setUbicacionActual(GarmentStates.CLIENTE);
            soldGarmentUnit.setFechaActualizacion(now);
            soldGarmentUnit = garmentUnitRepository.save(soldGarmentUnit);
        }

        return mapToResponse(soldGarmentUnit);
    }

    @Override
    @Transactional
    public GarmentUnitResponse releaseSale(Long id, String canalVenta) {

        GarmentUnit garmentUnit = garmentUnitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prenda no encontrada"));

        if (!GarmentStates.VENDIDA.equals(garmentUnit.getEstadoComercial())) {
            throw new BusinessException("Solo se puede liberar una prenda en estado VENDIDA");
        }

        garmentUnit.setEstadoComercial(GarmentStates.DISPONIBLE);

        if (GarmentStates.CANAL_TIENDA_FISICA.equals(normalize(canalVenta))) {
            garmentUnit.setUbicacionActual(GarmentStates.TIENDA_FISICA);
        }

        garmentUnit.setFechaActualizacion(LocalDateTime.now(ZoneId.systemDefault()));

        return mapToResponse(garmentUnitRepository.save(garmentUnit));
    }

    @Override
    @Transactional
    public GarmentUnitResponse reserve(Long id) {

        GarmentUnit garmentUnit = garmentUnitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prenda no encontrada"));

        int updated = garmentUnitRepository.changeCommercialStateIf(
                id,
                GarmentStates.DISPONIBLE,
                GarmentStates.RESERVADA,
                ONLINE_LOCATIONS,
                LocalDateTime.now(ZoneId.systemDefault())
        );

        if (updated == 0) {
            throw new BusinessException(explainWhyNotReservable(garmentUnit));
        }

        return reload(id);
    }

    @Override
    @Transactional
    public GarmentUnitResponse confirmReservation(Long id) {
        return changeReservedGarment(id, GarmentStates.VENDIDA);
    }

    @Override
    @Transactional
    public GarmentUnitResponse releaseReservation(Long id) {
        return changeReservedGarment(id, GarmentStates.DISPONIBLE);
    }

    private GarmentUnitResponse changeReservedGarment(Long id, String nuevoEstado) {

        GarmentUnit garmentUnit = garmentUnitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prenda no encontrada"));

        int updated = garmentUnitRepository.changeCommercialStateIf(
                id,
                GarmentStates.RESERVADA,
                nuevoEstado,
                GarmentStates.LOCATIONS,
                LocalDateTime.now(ZoneId.systemDefault())
        );

        if (updated == 0) {
            throw new BusinessException("La prenda no está reservada (estado: "
                    + garmentUnit.getEstadoComercial() + ")");
        }

        return reload(id);
    }

    private GarmentUnitResponse reload(Long id) {
        return garmentUnitRepository.findById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Prenda no encontrada"));
    }

    private String explainWhyNotReservable(GarmentUnit garmentUnit) {
        String estado = garmentUnit.getEstadoComercial();

        if (GarmentStates.RESERVADA.equals(estado)) {
            return "La prenda ya está reservada en otro pedido";
        }

        if (GarmentStates.SOLD_STATES.contains(estado)) {
            return "La prenda ya fue vendida";
        }

        if (!GarmentStates.DISPONIBLE.equals(estado)) {
            return "La prenda no está disponible para la venta (estado: " + estado + ")";
        }

        return "La prenda está en " + garmentUnit.getUbicacionActual()
                + "; la tienda online solo vende prendas en BODEGA o VENTA_ONLINE";
    }

    private List<String> allowedLocationsForChannel(String canal) {
        if (GarmentStates.CANAL_TIENDA_FISICA.equals(canal)) {
            return List.of(GarmentStates.TIENDA_FISICA);
        }

        if (GarmentStates.CANAL_ONLINE.equals(canal)) {
            return ONLINE_LOCATIONS;
        }

        throw new BusinessException("Canal de venta no válido: " + canal);
    }

    private String explainWhyNotSellable(GarmentUnit garmentUnit, String canal) {
        if (GarmentStates.SOLD_STATES.contains(garmentUnit.getEstadoComercial())) {
            return "La prenda ya fue vendida";
        }

        if (!GarmentStates.DISPONIBLE.equals(garmentUnit.getEstadoComercial())) {
            return "La prenda no está disponible para la venta (estado: "
                    + garmentUnit.getEstadoComercial() + ")";
        }

        if (GarmentStates.CANAL_TIENDA_FISICA.equals(canal)) {
            return "La prenda está en " + garmentUnit.getUbicacionActual()
                    + "; para venderla en tienda física debe estar en TIENDA_FISICA";
        }

        return "La prenda está en " + garmentUnit.getUbicacionActual()
                + "; para venderla online debe estar en BODEGA o VENTA_ONLINE";
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private void validateCreateRequest(GarmentUnitRequest request) {
        if (request.getProductId() == null) {
            throw new BusinessException("El producto es obligatorio");
        }

        if (request.getCollectionId() == null) {
            throw new BusinessException("La colección es obligatoria");
        }

        if (request.getDesignId() == null) {
            throw new BusinessException("El diseño es obligatorio");
        }

        if (request.getNumeroEdicion() == null || request.getNumeroEdicion() <= 0) {
            throw new BusinessException("El número de edición debe ser mayor a cero");
        }

        if (request.getTalla() == null || request.getTalla().isBlank()) {
            throw new BusinessException("La talla es obligatoria");
        }

        if (request.getColor() == null || request.getColor().isBlank()) {
            throw new BusinessException("El color es obligatorio");
        }
    }

    private GarmentUnitResponse mapToResponse(GarmentUnit garmentUnit) {
        return new GarmentUnitResponse(
                garmentUnit.getId(),
                garmentUnit.getProductId(),
                garmentUnit.getCollectionId(),
                garmentUnit.getProductionBatchId(),
                garmentUnit.getDesignId(),
                garmentUnit.getNumeroEdicion(),
                garmentUnit.getTalla(),
                garmentUnit.getColor(),
                garmentUnit.getEstadoProduccion(),
                garmentUnit.getEstadoComercial(),
                garmentUnit.getUbicacionActual(),
                garmentUnit.getFechaCreacion(),
                garmentUnit.getFechaActualizacion()
        );
    }
}
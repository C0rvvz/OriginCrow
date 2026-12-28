package com.origincrow.salesservice.service.order;

import java.util.Set;

/**
 * Quién hace la petición, según los encabezados que pone el API Gateway
 * (X-User-Id y X-User-Role). El gateway borra los que mande el cliente.
 */
public record Requester(Long userId, String rol) {

    /** Personal que gestiona pedidos: ve todos y actualiza el envío. */
    private static final Set<String> ORDER_STAFF = Set.of("ADMINISTRADOR", "TIENDA_FISICA");

    public boolean isStaff() {
        return rol != null && ORDER_STAFF.contains(rol);
    }

    public boolean owns(Long customerId) {
        return userId != null && userId.equals(customerId);
    }
}

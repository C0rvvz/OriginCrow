package com.origincrow.salesservice.repository;

import com.origincrow.salesservice.entity.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {

    List<CustomerOrder> findByCustomerIdOrderByFechaCreacionDesc(Long customerId);

    List<CustomerOrder> findAllByOrderByFechaCreacionDesc();

    List<CustomerOrder> findByEstadoOrderByFechaCreacionDesc(String estado);

    long countByCustomerIdAndEstado(Long customerId, String estado);

    List<CustomerOrder> findByEstadoAndFechaExpiracionBefore(String estado, LocalDateTime fecha);

    /** Pedidos cerrados (pagados o cancelados) que aún tienen prendas sin confirmar o liberar. */
    @Query("""
            select distinct o from CustomerOrder o join o.items i
             where o.estado in :estados and i.estadoReserva = :estadoReserva
            """)
    List<CustomerOrder> findWithPendingItems(
            @Param("estados") List<String> estados,
            @Param("estadoReserva") String estadoReserva
    );

    /**
     * Cambia el estado solo si el pedido sigue en el estado esperado. Un único UPDATE:
     * si el cliente paga justo cuando la tarea de vencimiento lo cancela, solo uno gana.
     */
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update CustomerOrder o
               set o.estado = :estadoNuevo,
                   o.fechaActualizacion = :fecha
             where o.id = :id
               and o.estado = :estadoActual
            """)
    int changeStateIf(
            @Param("id") Long id,
            @Param("estadoActual") String estadoActual,
            @Param("estadoNuevo") String estadoNuevo,
            @Param("fecha") LocalDateTime fecha
    );
}

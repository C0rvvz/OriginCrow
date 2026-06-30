package com.origincrow.salesservice.repository;

import com.origincrow.salesservice.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SaleRepository extends JpaRepository<Sale, Long> {

    List<Sale> findByGarmentUnitId(Long garmentUnitId);

    List<Sale> findByCustomerId(Long customerId);

    List<Sale> findByCanalVenta(String canalVenta);

    List<Sale> findByMetodoPago(String metodoPago);

    List<Sale> findByEstadoPago(String estadoPago);
}
package com.origincrow.qrservice.repository;

import com.origincrow.qrservice.entity.QrScanLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QrScanLogRepository extends JpaRepository<QrScanLog, Long> {

    List<QrScanLog> findTop200ByOrderByFechaDescIdDesc();

    List<QrScanLog> findTop200ByResultadoOrderByFechaDescIdDesc(String resultado);

    List<QrScanLog> findByQrTokenIdOrderByFechaDescIdDesc(Long qrTokenId);

    List<QrScanLog> findTop100ByCustomerIdOrderByFechaDescIdDesc(Long customerId);
}

package com.origincrow.authservice.repository;

import com.origincrow.authservice.entity.SecurityEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface SecurityEventRepository extends JpaRepository<SecurityEvent, Long> {

    List<SecurityEvent> findAllByOrderByFechaDesc(Pageable pagina);

    List<SecurityEvent> findByTipoInAndFechaAfterOrderByFechaDesc(List<String> tipos, LocalDateTime desde);

    long deleteByFechaBefore(LocalDateTime fecha);

    List<SecurityEvent> findByCorreoOrderByFechaDesc(String correo, Pageable pagina);
}

package com.origincrow.authservice.repository;

import com.origincrow.authservice.entity.Direccion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DireccionRepository extends JpaRepository<Direccion, Long> {

    List<Direccion> findByUser_IdOrderByPredeterminadaDescCreadaAsc(Long userId);

    Optional<Direccion> findByIdAndUser_Id(Long id, Long userId);

    long countByUser_Id(Long userId);

    long deleteByUser_Id(Long userId);
}

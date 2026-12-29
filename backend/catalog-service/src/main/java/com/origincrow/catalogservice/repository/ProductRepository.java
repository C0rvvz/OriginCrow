package com.origincrow.catalogservice.repository;

import com.origincrow.catalogservice.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByCollection_Id(Long collectionId);

    List<Product> findByDesign_Id(Long designId);

    long countByDesign_Id(Long designId);

    List<Product> findByEstado(String estado);

    Optional<Product> findBySlug(String slug);

    boolean existsBySlug(String slug);
}
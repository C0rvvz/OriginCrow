package com.origincrow.catalogservice.repository;

import com.origincrow.catalogservice.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByCollection_Id(Long collectionId);

    List<Product> findByDesign_Id(Long designId);

    List<Product> findByEstado(String estado);
}
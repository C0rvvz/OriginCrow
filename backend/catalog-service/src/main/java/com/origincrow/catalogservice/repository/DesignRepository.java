package com.origincrow.catalogservice.repository;

import com.origincrow.catalogservice.entity.Design;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DesignRepository extends JpaRepository<Design, Long> {

    List<Design> findByCollection_Id(Long collectionId);
}
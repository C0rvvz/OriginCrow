package com.origincrow.catalogservice.repository;

import com.origincrow.catalogservice.entity.Collection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollectionRepository extends JpaRepository<Collection, Long> {
}
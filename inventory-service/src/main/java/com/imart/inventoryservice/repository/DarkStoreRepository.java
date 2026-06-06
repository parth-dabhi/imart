package com.imart.inventoryservice.repository;

import com.imart.inventoryservice.entity.DarkStore;
import com.imart.inventoryservice.projection.DarkStoreSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DarkStoreRepository extends JpaRepository<DarkStore, UUID> {

    List<DarkStoreSummary> findAllProjectedBy();

    List<DarkStoreSummary> findByIsActive(Boolean isActive);

    boolean existsByPincodeAndIsActive(String pincode, Boolean isActive);
}

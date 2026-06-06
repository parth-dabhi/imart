package com.imart.deliveryservice.repository;

import com.imart.deliveryservice.entity.Rider;
import com.imart.deliveryservice.enums.RiderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RiderRepository extends JpaRepository<Rider, UUID> {

    Optional<Rider> findByPhone(String phone);

    boolean existsRiderByPhone(String phone);

    List<Rider> findByDarkStoreIdAndStatus(UUID darkStoreId, RiderStatus status);

    @Modifying
    @Query("UPDATE Rider r SET r.status = :status WHERE r.id = :id")
    int updateStatus(@Param("id") UUID id, @Param("status") RiderStatus status);

    @Modifying
    @Query("UPDATE Rider r SET r.status = :status, r.darkStoreId = null WHERE r.id = :id")
    int updateStatusAndClearDarkStore(@Param("id") UUID id, @Param("status") RiderStatus status);
}

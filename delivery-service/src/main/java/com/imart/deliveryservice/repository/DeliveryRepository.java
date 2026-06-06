package com.imart.deliveryservice.repository;

import com.imart.deliveryservice.entity.Delivery;
import com.imart.deliveryservice.enums.DeliveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, UUID> {

    Optional<Delivery> findByOrderId(UUID orderId);

    Optional<Delivery> findByOrderIdAndStatus(UUID orderId, DeliveryStatus status);

    @Modifying
    @Query("UPDATE Delivery d SET d.status = :status, d.acceptedAt = :acceptedAt WHERE d.orderId = :orderId")
    int updateStatusAndAcceptedAt(
            @Param("orderId") UUID orderId,
            @Param("status") DeliveryStatus status,
            @Param("acceptedAt") LocalDateTime acceptedAt
    );

    @Modifying
    @Query("UPDATE Delivery d SET d.status = :status, d.pickedUpAt = :pickedUpAt " +
           "WHERE d.orderId = :orderId AND d.riderId = :riderId AND d.status = :expectedStatus")
    int updateStatusAndPickedUpAt(
            @Param("orderId") UUID orderId,
            @Param("riderId") UUID riderId,
            @Param("expectedStatus") DeliveryStatus expectedStatus,
            @Param("status") DeliveryStatus status,
            @Param("pickedUpAt") LocalDateTime pickedUpAt
    );

    @Modifying
    @Query("UPDATE Delivery d SET d.status = :status " +
           "WHERE d.orderId = :orderId AND d.riderId = :riderId AND d.status = :expectedStatus")
    int updateStatusAndInTransitAt(
            @Param("orderId") UUID orderId,
            @Param("riderId") UUID riderId,
            @Param("expectedStatus") DeliveryStatus expectedStatus,
            @Param("status") DeliveryStatus status
    );

    @Modifying
    @Query("UPDATE Delivery d SET d.status = :status, d.reachedAt = :reachedAt " +
           "WHERE d.orderId = :orderId AND d.riderId = :riderId AND d.status = :expectedStatus")
    int updateStatusAndReachedAt(
            @Param("orderId") UUID orderId,
            @Param("riderId") UUID riderId,
            @Param("expectedStatus") DeliveryStatus expectedStatus,
            @Param("status") DeliveryStatus status,
            @Param("reachedAt") LocalDateTime reachedAt
    );

    @Modifying
    @Query("UPDATE Delivery d SET d.status = :status, d.deliveredAt = :deliveredAt " +
           "WHERE d.orderId = :orderId AND d.riderId = :riderId AND d.status = :expectedStatus")
    int updateStatusAndDeliveredAt(
            @Param("orderId") UUID orderId,
            @Param("riderId") UUID riderId,
            @Param("expectedStatus") DeliveryStatus expectedStatus,
            @Param("status") DeliveryStatus status,
            @Param("deliveredAt") LocalDateTime deliveredAt
    );

    @Modifying
    @Query("UPDATE Delivery d SET d.status = :status WHERE d.orderId = :orderId")
    int updateStatus(
            @Param("orderId") UUID orderId,
            @Param("status") DeliveryStatus status
    );
}

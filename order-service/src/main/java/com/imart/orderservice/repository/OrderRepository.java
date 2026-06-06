package com.imart.orderservice.repository;

import com.imart.orderservice.entity.Order;
import com.imart.orderservice.enums.FailureReason;
import com.imart.orderservice.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {

    List<Order> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<Order> findByStatus(OrderStatus status);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Order o SET o.status = :status, o.updatedAt = CURRENT_TIMESTAMP " +
           "WHERE o.id = :orderId")
    void updateOrderStatus(UUID orderId, OrderStatus status);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Order o SET o.status = :status, o.failureReason = :reason, o.updatedAt = CURRENT_TIMESTAMP " +
           "WHERE o.id = :orderId")
    void updateOrderStatusWithReason(UUID orderId, OrderStatus status, FailureReason reason);
}

package com.imart.orderservice.temporal.activity;

import com.imart.orderservice.entity.Order;
import com.imart.orderservice.entity.OrderItem;
import com.imart.orderservice.enums.FailureReason;
import com.imart.orderservice.enums.OrderStatus;
import com.imart.orderservice.exception.OrderNotFoundException;
import com.imart.orderservice.kafka.event.DeliveryAssignEvent;
import com.imart.orderservice.kafka.event.OrderInitiateEvent;
import com.imart.orderservice.repository.OrderItemRepository;
import com.imart.orderservice.repository.OrderRepository;
import io.temporal.spring.boot.ActivityImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@ActivityImpl(taskQueues = "order-task-queue")
@RequiredArgsConstructor
@Slf4j
public class OrderActivityImpl implements OrderActivity {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topics.delivery-assign}")
    private String deliveryAssignTopic;

    @Override
    @Transactional
    public void createOrder(String orderId, String workflowId,
                            OrderInitiateEvent event, Map<String, Object> addressSnapshot) {
        UUID parsedOrderId = UUID.fromString(orderId);

        // Idempotency guard — Temporal may retry this activity.
        // If the order row already exists (previous attempt partially succeeded), skip re-insert.
        if (orderRepository.existsById(parsedOrderId)) {
            log.warn("createOrder called for already-existing orderId={} — skipping (Temporal retry)", orderId);
            return;
        }

        Order order = Order.builder()
                .id(parsedOrderId)
                .userId(UUID.fromString(event.userId()))
                .darkStoreId(UUID.fromString(event.darkStoreId()))
                .status(OrderStatus.PENDING)
                .totalAmount(event.totalAmount())
                .addressId(UUID.fromString(event.addressId()))
                .addressSnapshot(addressSnapshot)
                .workflowId(workflowId)
                .build();

        orderRepository.save(order);

        List<OrderItem> orderItems = event.items().stream()
                .map(item -> OrderItem.builder()
                        .orderId(parsedOrderId)
                        .productId(item.productId())
                        .quantity(item.quantity())
                        .unitPrice(item.unitPrice())
                        .lineTotal(item.lineTotal())
                        .build())
                .toList();

        orderItemRepository.saveAll(orderItems);
        log.info("Order created: orderId={}", orderId);
    }

    @Override
    @Transactional
    public void updateStatus(String orderId, OrderStatus status) {
        orderRepository.updateOrderStatus(UUID.fromString(orderId), status);
        log.info("Order status updated: orderId={}, status={}", orderId, status);
    }

    @Override
    @Transactional
    public void updateStatusWithReason(String orderId, OrderStatus status, FailureReason reason) {
        orderRepository.updateOrderStatusWithReason(UUID.fromString(orderId), status, reason);
        log.info("Order status updated: orderId={}, status={}, reason={}", orderId, status, reason);
    }

    @Override
    public void publishDeliveryAssign(String orderId, String userId, String darkStoreId) {
        DeliveryAssignEvent event = new DeliveryAssignEvent(
                orderId, userId, darkStoreId
        );
        kafkaTemplate.send(deliveryAssignTopic, orderId, event);
        log.info("Published delivery.assign for orderId={}", orderId);
    }
}

package com.imart.deliveryservice.service;

import com.imart.deliveryservice.client.OrderServiceClient;
import com.imart.deliveryservice.dto.AcceptOrderResponse;
import com.imart.deliveryservice.dto.DeliveryResponse;
import com.imart.deliveryservice.dto.NewOrderNotification;
import com.imart.deliveryservice.dto.OrderDetailsResponse;
import com.imart.deliveryservice.entity.Delivery;
import com.imart.deliveryservice.entity.Rider;
import com.imart.deliveryservice.enums.DeliveryStatus;
import com.imart.deliveryservice.enums.RiderStatus;
import com.imart.deliveryservice.exception.DeliveryNotFoundException;
import com.imart.deliveryservice.exception.InvalidStateTransitionException;
import com.imart.deliveryservice.exception.OrderAcceptanceExpiredException;
import com.imart.deliveryservice.exception.RiderNotFoundException;
import com.imart.deliveryservice.kafka.event.DeliveryAcceptedEvent;
import com.imart.deliveryservice.kafka.event.DeliveryAssignEvent;
import com.imart.deliveryservice.kafka.event.DeliveryCompletedEvent;
import com.imart.deliveryservice.kafka.event.DeliveryFailedEvent;
import com.imart.deliveryservice.repository.DeliveryRepository;
import com.imart.deliveryservice.repository.RiderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryServiceImpl implements DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final RiderRepository riderRepository;
    private final RiderPoolService riderPoolService;
    private final RiderLocationService riderLocationService;
    private final OrderServiceClient orderServiceClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final SimpMessagingTemplate messagingTemplate;
    private final OfferTimeoutService offerTimeoutService;

    @Value("${kafka.topics.delivery-accepted}")
    private String deliveryAcceptedTopic;

    @Value("${kafka.topics.delivery-completed}")
    private String deliveryCompletedTopic;

    @Value("${kafka.topics.delivery-failed}")
    private String deliveryFailedTopic;

    @Value("${delivery.assignment.timeout-seconds}")
    private int timeoutSeconds;

    @Value("${delivery.assignment.rider-pool-ttl-minutes}")
    private int triedKeyTtlMinutes;

    // FIFO Assignment

    @Override
    @Transactional
    public void initiateAssignment(
            DeliveryAssignEvent event
    ) {
        log.info("Initiating assignment for orderId={}", event.orderId());

        String nextRiderId = riderPoolService.getNextUntriedRider(
                event.darkStoreId(), UUID.fromString(event.orderId())
        );

        if (nextRiderId == null) {
            log.warn("No riders available for orderId={}", event.orderId());
            failDelivery(event.orderId(), "No riders available in darkStore");
            return;
        }

        assignToRider(event, nextRiderId);
    }

    @Override
    @Transactional
    public void escalateToNextRider(String orderId) {
        UUID orderUuid = UUID.fromString(orderId);

        Delivery delivery = findDelivery(orderUuid);

        // Guard: if already accepted, timeout fired late — ignore
        if (delivery.getStatus() != DeliveryStatus.PENDING_ACCEPTANCE) {
            log.info("Timeout fired for orderId={} but status is {} — ignoring",
                    orderUuid, delivery.getStatus());
            return;
        }

        String currentRiderId = delivery.getRiderId().toString();
        String darkStoreId    = delivery.getDarkStoreId().toString();

        // Mark current rider as tried — stays in pool for future orders
        riderPoolService.markRiderAsTried(
                orderUuid, currentRiderId, Duration.ofMinutes(triedKeyTtlMinutes)
        );

        log.info("Rider {} timed out for orderId={}, escalating...", currentRiderId, orderId);

        // Find next untried rider
        String nextRiderId = riderPoolService.getNextUntriedRider(darkStoreId, orderUuid);

        if (nextRiderId == null) {
            log.warn("All riders exhausted for orderId={}", orderId);
            failDelivery(orderId, "All riders timed out");
            return;
        }

        // Fetch event context from Order Service to re-assign
        // Update delivery with new rider + increment attempt
        delivery.setRiderId(UUID.fromString(nextRiderId));
        delivery.setAttempt(delivery.getAttempt() + 1);
        delivery.setAssignedAt(LocalDateTime.now());
        deliveryRepository.save(delivery);

        // Notify new rider via WebSocket
        notifyRider(nextRiderId, orderId, darkStoreId, delivery.getAttempt());

        // Schedule next 60s timeout
        offerTimeoutService.createOffer(orderId, nextRiderId, delivery.getAttempt(), timeoutSeconds);

        log.info("Escalated orderId={} to rider={} (attempt {})",
                orderId, nextRiderId, delivery.getAttempt());
    }

    // Rider Actions

    @Override
    @Transactional
    public AcceptOrderResponse acceptOrder(String orderId, String riderId) {

        UUID orderUuid = UUID.fromString(orderId);

        // Verify Redis key still exists
        if (!offerTimeoutService.isOfferActive(orderId)) {
            throw new OrderAcceptanceExpiredException(orderId);
        }

        Delivery delivery = findDelivery(orderUuid);

        // Validate delivery is still pending acceptance
        if (delivery.getStatus() != DeliveryStatus.PENDING_ACCEPTANCE) {
            throw new OrderAcceptanceExpiredException(orderId);
        }

        // Validate this rider is the currently assigned one
        if (!delivery.getRiderId().toString().equals(riderId)) {
            throw new OrderAcceptanceExpiredException(
                    "Rider " + riderId + " is not assigned to order " + orderId
            );
        }

        // Delete Redis key
        offerTimeoutService.deleteOffer(orderId);

        // Update delivery status
        deliveryRepository.updateStatusAndAcceptedAt(orderUuid, DeliveryStatus.ASSIGNED, LocalDateTime.now());

        // Remove rider from FIFO pool — they are now working
        Rider rider = findRiderById(delivery.getRiderId().toString());
        riderPoolService.removeRiderFromPool(
                delivery.getDarkStoreId().toString(), riderId
        );

        // Update rider status
        riderRepository.updateStatus(UUID.fromString(riderId), RiderStatus.ASSIGNED);

        // Publish delivery.accepted → Order Service → signals Temporal workflow
        kafkaTemplate.send(deliveryAcceptedTopic, orderId,
                new DeliveryAcceptedEvent(orderId, riderId, rider.getName(), rider.getPhone())
        );

        messagingTemplate.convertAndSend("/topic/order/" + orderId + "/status", Map.of("status", "ASSIGNED"));

        log.info("Rider {} accepted orderId={}", riderId, orderId);

        // Fetch full order details from Order Service for rider context
        return buildAcceptResponse(orderId, rider);
    }

    @Override
    @Transactional
    public DeliveryResponse markPickedUp(String orderId, String riderId) {
        LocalDateTime pickedUpAt = LocalDateTime.now();
        int updated = deliveryRepository.updateStatusAndPickedUpAt(
                UUID.fromString(orderId),
                UUID.fromString(riderId),
                DeliveryStatus.ASSIGNED,
                DeliveryStatus.PICKED_UP,
                pickedUpAt
        );

        if (updated == 0) {
            validateAndGetDelivery(orderId, riderId, DeliveryStatus.ASSIGNED);
        }

        riderRepository.updateStatus(UUID.fromString(riderId), RiderStatus.PICKED_UP);

        messagingTemplate.convertAndSend("/topic/order/" + orderId + "/status", Map.of("status", "PICKED_UP"));

        log.info("Rider {} picked up order {}", riderId, orderId);
        return toResponse(findDelivery(UUID.fromString(orderId)));
    }

    @Override
    @Transactional
    public DeliveryResponse markInTransit(String orderId, String riderId) {
        UUID orderUuid = UUID.fromString(orderId);
        UUID riderUuid = UUID.fromString(riderId);

        int updated = deliveryRepository.updateStatusAndInTransitAt(
                orderUuid,
                riderUuid,
                DeliveryStatus.PICKED_UP,
                DeliveryStatus.IN_TRANSIT
        );

        if (updated == 0) {
            validateAndGetDelivery(orderId, riderId, DeliveryStatus.PICKED_UP);
        }

        riderRepository.updateStatus(riderUuid, RiderStatus.IN_TRANSIT);

        messagingTemplate.convertAndSend("/topic/order/" + orderId + "/status", Map.of("status", "IN_TRANSIT"));

        log.info("Rider {} is in transit for order {}", riderId, orderId);
        return toResponse(findDelivery(orderUuid));
    }

    @Override
    @Transactional
    public DeliveryResponse markReached(String orderId, String riderId) {
        LocalDateTime reachedAt = LocalDateTime.now();
        UUID orderUuid = UUID.fromString(orderId);
        UUID riderUuid = UUID.fromString(riderId);

        int updated = deliveryRepository.updateStatusAndReachedAt(
                orderUuid,
                riderUuid,
                DeliveryStatus.IN_TRANSIT,
                DeliveryStatus.REACHED,
                reachedAt
        );

        if (updated == 0) {
            validateAndGetDelivery(orderId, riderId, DeliveryStatus.IN_TRANSIT);
        }

        riderRepository.updateStatus(UUID.fromString(riderId), RiderStatus.REACHED);

        messagingTemplate.convertAndSend("/topic/order/" + orderId + "/status", Map.of("status", "REACHED"));

        log.info("Rider {} reached destination for order {}", riderId, orderId);
        return toResponse(findDelivery(orderUuid));
    }

    @Override
    @Transactional
    public DeliveryResponse markDelivered(String orderId, String riderId) {
        LocalDateTime deliveredAt = LocalDateTime.now();
        UUID orderUuid = UUID.fromString(orderId);
        UUID riderUuid = UUID.fromString(riderId);

        int updated = deliveryRepository.updateStatusAndDeliveredAt(
                orderUuid,
                riderUuid,
                DeliveryStatus.REACHED,
                DeliveryStatus.DELIVERED,
                deliveredAt
        );

        if (updated == 0) {
            validateAndGetDelivery(orderId, riderId, DeliveryStatus.REACHED);
        }

        // Rider goes OFFLINE — must return to dark store and call goOnline() again
        riderRepository.updateStatusAndClearDarkStore(UUID.fromString(riderId), RiderStatus.OFFLINE);

        // Remove live location from Redis
        riderLocationService.removeLocation(riderId);

        // Publish delivery.completed → Order Service → signals Temporal workflow
        kafkaTemplate.send(deliveryCompletedTopic, orderId,
                new DeliveryCompletedEvent(orderId, riderId)
        );

        messagingTemplate.convertAndSend("/topic/order/" + orderId + "/status", Map.of("status", "DELIVERED"));

        log.info("Order {} delivered by rider {}", orderId, riderId);
        return toResponse(findDelivery(orderUuid));
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryResponse getDelivery(String orderId) {
        return toResponse(findDelivery(UUID.fromString(orderId)));
    }

    // Private helpers

    private void assignToRider(DeliveryAssignEvent event,
                               String riderId) {
        // Create delivery record
        Delivery delivery = Delivery.builder()
                .orderId(UUID.fromString(event.orderId()))
                .riderId(UUID.fromString(riderId))
                .darkStoreId(UUID.fromString(event.darkStoreId()))
                .status(DeliveryStatus.PENDING_ACCEPTANCE)
                .attempt(1)
                .build();
        deliveryRepository.save(delivery);

        // Notify rider via WebSocket — new order popup with 60s countdown
        notifyRider(riderId, event.orderId(), event.darkStoreId(), 1);

        // Schedule 60s timeout — if not accepted, escalate to next rider
        offerTimeoutService.createOffer(event.orderId(), riderId, 1, timeoutSeconds);

        log.info("Order {} assigned to rider {} (attempt {})", event.orderId(), riderId, 1);
    }

    private void failDelivery(String orderId, String reason) {
        // Update delivery status via @Query modifying method
        deliveryRepository.updateStatus(UUID.fromString(orderId), DeliveryStatus.FAILED);

        // Publish delivery.failed → Order Service → compensates
        kafkaTemplate.send(deliveryFailedTopic, orderId,
                new DeliveryFailedEvent(orderId, reason)
        );
        log.error("Delivery FAILED for orderId={}: {}", orderId, reason);
    }

    private void notifyRider(String riderId, String orderId,
                             String darkStoreId, int attempt) {
        // WebSocket push to rider app
        // Rider app subscribes to /topic/rider/{riderId}/new-order
        String topic = "/topic/rider/" + riderId + "/new-order";
        messagingTemplate.convertAndSend(
                topic,
                new NewOrderNotification(orderId, darkStoreId, timeoutSeconds, attempt)
        );
        log.debug("Notified rider {} of new order {}", riderId, orderId);
    }

    private AcceptOrderResponse buildAcceptResponse(String orderId, Rider rider) {
        OrderDetailsResponse order = orderServiceClient.getOrder(orderId);

        // Extract address from snapshot (JSONB map)
        Map<String, Object> snapshot = (Map<String, Object>) order.addressSnapshot();
        double lat = Double.parseDouble(snapshot.get("latitude").toString());
        double lng = Double.parseDouble(snapshot.get("longitude").toString());
        String mapsLink = "https://maps.google.com/?q=" + lat + "," + lng;

        AcceptOrderResponse.CustomerDetails customer = new AcceptOrderResponse.CustomerDetails(
                snapshot.getOrDefault("name", "Customer").toString(),
                snapshot.getOrDefault("phone", "").toString(),
                snapshot.getOrDefault("addressLine", "").toString(),
                snapshot.getOrDefault("city", "").toString(),
                snapshot.getOrDefault("pincode", "").toString(),
                lat, lng,
                mapsLink
        );

        AcceptOrderResponse.StoreDetails store = new AcceptOrderResponse.StoreDetails(
                order.darkStoreId(),
                "https://maps.google.com/?q=" + order.darkStoreId()
        );

        return new AcceptOrderResponse(
                orderId,
                order.items(),
                order.totalAmount(),
                customer,
                store
        );
    }

    private void validateAndGetDelivery(String orderId, String riderId,
                                        DeliveryStatus expectedStatus) {
        Delivery delivery = findDelivery(UUID.fromString(orderId));

        if (delivery.getStatus() != expectedStatus) {
            throw new InvalidStateTransitionException(
                    delivery.getStatus().name(), expectedStatus.name()
            );
        }
        if (!delivery.getRiderId().toString().equals(riderId)) {
            throw new RiderNotFoundException("Rider " + riderId + " not assigned to order " + orderId);
        }
    }

    private Delivery findDelivery(UUID orderId) {
        return deliveryRepository.findByOrderId(orderId)
                .orElseThrow(() -> new DeliveryNotFoundException(orderId));
    }

    private Rider findRiderById(String riderId) {
        return riderRepository.findById(UUID.fromString(riderId))
                .orElseThrow(() -> new RiderNotFoundException(riderId));
    }

    private DeliveryResponse toResponse(Delivery delivery) {
        Rider rider = null;
        if (delivery.getRiderId() != null) {
            rider = riderRepository.findById(delivery.getRiderId()).orElse(null);
        }
        return new DeliveryResponse(
                delivery.getId(),
                delivery.getOrderId(),
                rider != null ? rider.getId() : null,
                rider != null ? rider.getName() : null,
                rider != null ? rider.getPhone() : null,
                delivery.getDarkStoreId(),
                delivery.getStatus(),
                delivery.getAttempt(),
                delivery.getAssignedAt(),
                delivery.getAcceptedAt(),
                delivery.getPickedUpAt(),
                delivery.getReachedAt(),
                delivery.getDeliveredAt()
        );
    }
}

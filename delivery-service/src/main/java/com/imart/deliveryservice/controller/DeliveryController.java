package com.imart.deliveryservice.controller;

import com.imart.deliveryservice.dto.AcceptOrderResponse;
import com.imart.deliveryservice.dto.DeliveryResponse;
import com.imart.deliveryservice.service.DeliveryService;
import com.imart.deliveryservice.service.RideSimulationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/deliveries")
@RequiredArgsConstructor
public class DeliveryController {

    private final DeliveryService deliveryService;
    private final RideSimulationService rideSimulationService;

    /**
     * GET /api/v1/deliveries/{orderId}
     * Get delivery status and details.
     */
    @GetMapping("/{orderId}")
    public ResponseEntity<DeliveryResponse> getDelivery(@PathVariable String orderId) {
        return ResponseEntity.ok(deliveryService.getDelivery(orderId));
    }

    /**
     * POST /api/v1/deliveries/{orderId}/accept?riderId=
     * Rider accepts the order within 60s window.
     * Returns full order + customer + store details with Google Maps link.
     */
    @PostMapping("/{orderId}/accept")
    public ResponseEntity<AcceptOrderResponse> acceptOrder(
            @PathVariable String orderId,
            @RequestParam String riderId
    ) {
        return ResponseEntity.ok(deliveryService.acceptOrder(orderId, riderId));
    }

    /**
     * PATCH /api/v1/deliveries/{orderId}/pickup?riderId=
     * Rider collected bag from dark store.
     */
    @PatchMapping("/{orderId}/pickup")
    public ResponseEntity<DeliveryResponse> markPickedUp(
            @PathVariable String orderId,
            @RequestParam String riderId
    ) {
        return ResponseEntity.ok(deliveryService.markPickedUp(orderId, riderId));
    }

    /**
     * PATCH /api/v1/deliveries/{orderId}/in-transit?riderId=
     * Rider is on the way to customer.
     */
    @PatchMapping("/{orderId}/in-transit")
    public ResponseEntity<DeliveryResponse> markInTransit(
            @PathVariable String orderId,
            @RequestParam String riderId) {
        return ResponseEntity.ok(deliveryService.markInTransit(orderId, riderId));
    }

    /**
     * PATCH /api/v1/deliveries/{orderId}/reached?riderId=
     * Rider reached customer location.
     */
    @PatchMapping("/{orderId}/reached")
    public ResponseEntity<DeliveryResponse> markReached(
            @PathVariable String orderId,
            @RequestParam String riderId) {
        return ResponseEntity.ok(deliveryService.markReached(orderId, riderId));
    }

    /**
     * PATCH /api/v1/deliveries/{orderId}/complete?riderId=
     * Rider handed order to customer.
     * Triggers delivery.completed Kafka event → Order Service → Temporal signal.
     * Rider status set to OFFLINE — must call /online again after returning to store.
     */
    @PatchMapping("/{orderId}/complete")
    public ResponseEntity<DeliveryResponse> markDelivered(
            @PathVariable String orderId,
            @RequestParam String riderId) {
        return ResponseEntity.ok(deliveryService.markDelivered(orderId, riderId));
    }

    /**
     * POST /api/v1/deliveries/{orderId}/simulate
     * Simulates rider journey using Geoapify
     */
    @PostMapping("/{orderId}/simulate")
    public ResponseEntity<Void> simulateRide(
            @PathVariable String orderId,
            @RequestParam String riderId,
            @RequestParam double startLat,
            @RequestParam double startLng,
            @RequestParam double endLat,
            @RequestParam double endLng) {
        rideSimulationService.simulateRide(orderId, riderId, startLat, startLng, endLat, endLng);
        return ResponseEntity.accepted().build();
    }
}

package com.imart.orderservice.controller;

import com.imart.orderservice.kafka.event.DeliveryAssignedEvent;
import com.imart.orderservice.kafka.event.DeliveryCompletedEvent;
import com.imart.orderservice.temporal.workflow.OrderWorkflow;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowNotFoundException;
import io.temporal.client.WorkflowOptions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/simulate")
@RequiredArgsConstructor
public class SimulateController {

    private final WorkflowClient workflowClient;

    /**
     * POST /api/v1/simulate/{orderId}/rider-assigned
     * Simulates the Delivery Service sending a rider-assigned signal to the workflow.
     *
     * The orderId == workflowId (set in OrderEventConsumer), so we can look up
     * the running workflow directly with the orderId.
     *
     * Body (optional fields — defaults provided for convenience):
     * {
     *   "riderId":    "rider-001",
     *   "riderName":  "Ravi Kumar",
     *   "riderPhone": "+91-9876543210"
     * }
     */
    @PostMapping("/{orderId}/rider-assigned")
    public ResponseEntity<String> simulateRiderAssigned(
            @PathVariable String orderId,
            @RequestBody(required = false) RiderAssignedRequest body
    ) {
        RiderAssignedRequest req = body != null ? body
                : new RiderAssignedRequest("rider-sim-001", "Test Rider", "+91-9999999999");

        log.info("Simulating rider-assigned signal for orderId={}, riderId={}", orderId, req.riderId());

        try {
            OrderWorkflow workflow = workflowClient.newWorkflowStub(OrderWorkflow.class, orderId);

            workflow.onDeliveryAssigned(new DeliveryAssignedEvent(
                    orderId,
                    req.riderId(),
                    req.riderName(),
                    req.riderPhone()
            ));

            log.info("rider-assigned signal sent for orderId={}", orderId);
            return ResponseEntity.ok("Signal [onDeliveryAssigned] sent to workflow: " + orderId);

        } catch (WorkflowNotFoundException e) {
            log.warn("Workflow not found for orderId={}", orderId);
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * POST /api/v1/simulate/{orderId}/delivered
     * Simulates the rider marking the order as delivered.
     * Sends onDeliveryCompleted signal to the running workflow.
     */
    @PostMapping("/{orderId}/delivered")
    public ResponseEntity<String> simulateDelivered(
            @PathVariable String orderId,
            @RequestBody(required = false) DeliveredRequest body
    ) {
        DeliveredRequest req = body != null ? body
                : new DeliveredRequest("rider-sim-001");

        log.info("Simulating delivered signal for orderId={}, riderId={}", orderId, req.riderId());

        try {
            OrderWorkflow workflow = workflowClient.newWorkflowStub(OrderWorkflow.class, orderId);

            workflow.onDeliveryCompleted(new DeliveryCompletedEvent(
                    orderId,
                    req.riderId()
            ));

            log.info("delivered signal sent for orderId={}", orderId);
            return ResponseEntity.ok("Signal [onDeliveryCompleted] sent to workflow: " + orderId);

        } catch (WorkflowNotFoundException e) {
            log.warn("Workflow not found for orderId={}", orderId);
            return ResponseEntity.notFound().build();
        }
    }

    // Request bodies

    public record RiderAssignedRequest(
            String riderId,
            String riderName,
            String riderPhone
    ) {}

    public record DeliveredRequest(
            String riderId
    ) {}
}

package com.imart.orderservice.kafka;

import com.imart.orderservice.client.UserServiceClient;
import com.imart.orderservice.dto.AddressResponse;
import com.imart.orderservice.kafka.event.OrderInitiateEvent;
import com.imart.orderservice.temporal.workflow.OrderWorkflow;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventConsumer {

    private final WorkflowClient workflowClient;
    private final UserServiceClient userServiceClient;

    @KafkaListener(
            topics = "${kafka.topics.order-initiate}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "orderInitiateListenerFactory"
    )
    public void onOrderInitiate(OrderInitiateEvent event) {
        String orderId = UUID.randomUUID().toString();

        log.info("Received order.initiate for userId={}, orderId={}", event.userId(), orderId);

        // Fetch and snapshot address BEFORE starting workflow
        // If User Service is down here, order is not created — fail fast
        Map<String, Object> addressSnapshot = fetchAddressSnapshot(
                event.userId(), event.addressId()
        );

        // workflowId = orderId — makes it easy to send Signals later
        WorkflowOptions options = WorkflowOptions.newBuilder()
                .setWorkflowId(orderId)
                .setTaskQueue("order-task-queue")
                .build();

        // Start workflow asynchronously — returns immediately
        // Temporal Worker picks it up from TaskQueue and executes
        OrderWorkflow workflow = workflowClient.newWorkflowStub(
                OrderWorkflow.class, options
        );

        WorkflowClient.start(workflow::processOrder, orderId, event, addressSnapshot);

        log.info("OrderWorkflow started: workflowId={}", orderId);
    }

    private Map<String, Object> fetchAddressSnapshot(String userId, String addressId) {
        AddressResponse address = userServiceClient.getAddress(
                UUID.fromString(userId),
                UUID.fromString(addressId)
        );
        // Convert to Map for JSONB storage
        return Map.of(
                "label",       address.label(),
                "addressId",   address.id().toString(),
                "addressLine", address.addressLine(),
                "city",        address.city(),
                "pincode",     address.pincode(),
                "latitude",    address.latitude(),
                "longitude",   address.longitude()
        );
    }
}

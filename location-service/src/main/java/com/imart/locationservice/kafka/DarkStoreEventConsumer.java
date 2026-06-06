package com.imart.locationservice.kafka;

import com.imart.locationservice.kafka.event.DarkStoreCreatedEvent;
import com.imart.locationservice.kafka.event.DarkStoreDeactivatedEvent;
import com.imart.locationservice.service.GeoIndexService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DarkStoreEventConsumer {

    private final GeoIndexService geoIndexService;

    /**
     * Keeps Redis GEO index in sync without restarts.
     * When Inventory Service creates a new dark store → add to GEO index.
     */
    @KafkaListener(
            topics = "${location-service.kafka.topics.dark-store-created}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onDarkStoreCreated(DarkStoreCreatedEvent event) {
        log.info("Received dark_store.created event: id={}, name={}", event.id(), event.name());
        geoIndexService.addDarkStore(
                event.id(),
                event.name(),
                event.latitude(),
                event.longitude()
        );
    }

    /**
     * When Inventory Service deactivates a dark store → remove from GEO index.
     * Users will no longer be matched to this store.
     */
    @KafkaListener(
            topics = "${location-service.kafka.topics.dark-store-deactivated}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onDarkStoreDeactivated(DarkStoreDeactivatedEvent event) {
        log.info("Received dark_store.deactivated event: id={}", event.id());
        geoIndexService.removeDarkStore(event.id());
    }
}

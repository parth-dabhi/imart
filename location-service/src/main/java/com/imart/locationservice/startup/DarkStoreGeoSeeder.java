package com.imart.locationservice.startup;

import com.imart.locationservice.client.InventoryServiceClient;
import com.imart.locationservice.dto.DarkStoreResponse;
import com.imart.locationservice.service.GeoIndexService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DarkStoreGeoSeeder {

    private final InventoryServiceClient inventoryServiceClient;
    private final GeoIndexService geoIndexService;

    /**
     * On startup: fetch all active dark stores from Inventory Service
     * and seed Redis GEO index + meta hashes.
     * Runs once on ApplicationReadyEvent — after all beans are initialized.
     * If Inventory Service is down, logs warning and skips (Kafka events will backfill).
     */
    @EventListener(ApplicationReadyEvent.class)
    public void seedDarkStores() {
        log.info("Starting dark store GEO seeding...");
        try {
            List<DarkStoreResponse> activeDarkStores =
                    inventoryServiceClient.getAllActiveDarkStores(true);

            if (activeDarkStores == null || activeDarkStores.isEmpty()) {
                log.warn("No active dark stores found in Inventory Service. GEO index is empty.");
                return;
            }

            for (DarkStoreResponse store : activeDarkStores) {
                geoIndexService.addDarkStore(
                        store.id().toString(),
                        store.name(),
                        store.latitude(),
                        store.longitude()
                );
            }

            log.info("GEO seeding complete. {} dark stores indexed.", activeDarkStores.size());

        } catch (Exception e) {
            // Don't crash the service — Kafka events will keep index in sync
            log.error("GEO seeding failed (Inventory Service may be unavailable): {}", e.getMessage());
        }
    }
}

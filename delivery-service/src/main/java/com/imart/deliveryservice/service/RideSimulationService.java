package com.imart.deliveryservice.service;

import com.imart.deliveryservice.client.GeoapifyClient;
import com.imart.deliveryservice.dto.GeoapifyRoutingResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class RideSimulationService {

    private final GeoapifyClient geoapifyClient;
    private final RiderLocationService riderLocationService;
    private final DeliveryService deliveryService;

    @Async
    public void simulateRide(String orderId, String riderId, double startLat, double startLng, double endLat, double endLng) {
        log.info("Starting ride simulation for rider {}, order {}", riderId, orderId);

        GeoapifyRoutingResponse response = geoapifyClient.getRoute(startLat, startLng, endLat, endLng);

        if (response == null || response.features() == null || response.features().isEmpty()) {
            log.error("Failed to fetch route from Geoapify for simulation");
            return;
        }

        GeoapifyRoutingResponse.Feature feature = response.features().get(0);
        
        if (feature.geometry() == null || feature.geometry().coordinates() == null || feature.geometry().coordinates().isEmpty()) {
            log.error("No coordinates found in Geoapify route");
            return;
        }

        // Mark as picked up before starting the ride simulation
        try {
            deliveryService.markPickedUp(orderId, riderId);
        } catch (Exception e) {
            log.error("Failed to mark order as picked up: {}", e.getMessage());
        }

        // MultiLineString contains a list of lines, each line is a list of [lng, lat]
        List<List<Double>> pathCoordinates = feature.geometry().coordinates().get(0);

        log.info("Fetched {} points for simulation", pathCoordinates.size());

        // wait after picking up to simulate time spent at the dark store and starting the ride
        try {
            Thread.sleep(10000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Simulation interrupted", e);
        }

        try {
            deliveryService.markInTransit(orderId, riderId);
        } catch (Exception e) {
            log.error("Failed to update status after simulation: {}", e.getMessage());
        }

        for (List<Double> coord : pathCoordinates) {
            double lng = coord.get(0);
            double lat = coord.get(1);

            riderLocationService.updateLocation(riderId, orderId, lat, lng);

            try {
                // 1-second delay between location updates
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Simulation interrupted", e);
                break;
            }
        }

        log.info("Simulation completed for rider {}", riderId);

        try {
            deliveryService.markReached(orderId, riderId);
            Thread.sleep(10000);
            deliveryService.markDelivered(orderId, riderId);
        } catch (Exception e) {
            log.error("Failed to update status after simulation: {}", e.getMessage());
        }
    }
}

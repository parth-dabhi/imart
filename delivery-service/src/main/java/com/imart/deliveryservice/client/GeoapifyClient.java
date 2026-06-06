package com.imart.deliveryservice.client;

import com.imart.deliveryservice.config.GeoapifyConfig;
import com.imart.deliveryservice.dto.GeoapifyRoutingResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
@Slf4j
public class GeoapifyClient {

    private final RestClient geoapifyRestClient;
    private final GeoapifyConfig geoapifyConfig;

    public GeoapifyRoutingResponse getRoute(double startLat, double startLng, double endLat, double endLng) {
        String waypoints = startLat + "," + startLng + "|" + endLat + "," + endLng;

        try {
            return geoapifyRestClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/routing")
                            .queryParam("waypoints", waypoints)
                            .queryParam("mode", "drive")
                            .queryParam("apiKey", geoapifyConfig.getApiKey())
                            .build())
                    .retrieve()
                    .body(GeoapifyRoutingResponse.class);

        } catch (Exception e) {
            log.error("Geoapify routing call failed: {}", e.getMessage());
            return null;
        }
    }
}

package com.imart.locationservice.client;

import com.imart.locationservice.config.GeoapifyConfig;
import com.imart.locationservice.dto.DarkStoreMeta;
import com.imart.locationservice.dto.GeoapifyRouteMatrixRequest;
import com.imart.locationservice.dto.GeoapifyRouteMatrixResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class GeoapifyClient {

    private final RestClient geoapifyRestClient;
    private final GeoapifyConfig geoapifyConfig;

    public GeoapifyRouteMatrixResponse getRouteMatrix(
            double userLat,
            double userLng,
            List<DarkStoreMeta> stores
    ) {

        List<GeoapifyRouteMatrixRequest.LocationPoint> source = List.of(
                new GeoapifyRouteMatrixRequest.LocationPoint(
                        List.of(userLng, userLat)
                )
        );

        List<GeoapifyRouteMatrixRequest.LocationPoint> targets =
                stores.stream()
                        .map(store -> new GeoapifyRouteMatrixRequest.LocationPoint(
                                List.of(
                                        store.longitude(),
                                        store.latitude()
                                )
                        ))
                        .toList();

        GeoapifyRouteMatrixRequest request =
                new GeoapifyRouteMatrixRequest(
                        "motorcycle",
                        source,
                        targets,
                        "balanced",
                        "approximated"
                );

        try {

            return geoapifyRestClient.post()
                    .uri(uriBuilder -> uriBuilder
                            .path("/routematrix")
                            .queryParam("apiKey", geoapifyConfig.getApiKey())
                            .build())
                    .body(request)
                    .retrieve()
                    .body(GeoapifyRouteMatrixResponse.class);

        } catch (Exception e) {

            log.error("Geoapify matrix call failed: {}", e.getMessage());

            return null;
        }
    }
}

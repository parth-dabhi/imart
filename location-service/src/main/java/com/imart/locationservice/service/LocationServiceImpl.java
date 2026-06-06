package com.imart.locationservice.service;

import com.imart.locationservice.client.GeoapifyClient;
import com.imart.locationservice.config.GeoapifyConfig;
import com.imart.locationservice.dto.*;
import com.imart.locationservice.exception.NoDarkStoreAvailableException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class LocationServiceImpl implements LocationService {

    private final GeoIndexService geoIndexService;
    private final GeoapifyClient geoapifyClient;
    private final GeoapifyConfig geoapifyConfig;

    // Two dark stores are considered "equal distance" if road distance differs by <= 100m
    private static final double DISTANCE_EQUALITY_THRESHOLD_METERS = 100.0;

    @Override
    public NearestStoreResponse findNearestStore(NearestStoreRequest request) {

        double userLat = request.latitude();
        double userLng = request.longitude();

        // STEP 1 — GEOSEARCH

        List<DarkStoreMeta> candidates =
                geoIndexService.findNearestCandidates(
                        userLat,
                        userLng,
                        geoapifyConfig.getCandidateRadiusKm(),
                        geoapifyConfig.getCandidateCount()
                );

        // Fallback radius expansion
        if (candidates.isEmpty()) {

            log.info(
                    "No stores found within {}km, expanding search to {}km",
                    geoapifyConfig.getCandidateRadiusKm(),
                    geoapifyConfig.getExpandedRadiusKm()
            );

            candidates = geoIndexService.findNearestCandidates(
                    userLat,
                    userLng,
                    geoapifyConfig.getExpandedRadiusKm(),
                    geoapifyConfig.getCandidateCount()
            );
        }

        if (candidates.isEmpty()) {
            throw new NoDarkStoreAvailableException(userLat, userLng);
        }

        log.info(
                "Found {} GEO candidates for user location [{}, {}]",
                candidates.size(),
                userLat,
                userLng
        );

        // STEP 2 — ROUTE MATRIX API (SINGLE API CALL)

        GeoapifyRouteMatrixResponse matrixResponse =
                geoapifyClient.getRouteMatrix(
                        userLat,
                        userLng,
                        candidates
                );

        if (matrixResponse == null
                || matrixResponse.sources_to_targets() == null
                || matrixResponse.sources_to_targets().isEmpty()) {

            throw new NoDarkStoreAvailableException(userLat, userLng);
        }

        List<GeoapifyRouteMatrixResponse.RouteMatrixEntry> routes =
                matrixResponse.sources_to_targets().get(0);

        // STEP 3 — FILTER SERVICEABLE STORES

        List<NearestStoreResponse> routableStores = new ArrayList<>();

        for (GeoapifyRouteMatrixResponse.RouteMatrixEntry route : routes) {

            DarkStoreMeta candidate =
                    candidates.get(route.target_index());

            double roadDistanceMeters = route.distance();
            double timeSeconds = route.time();

            // Ignore unreachable stores
            if (roadDistanceMeters <= 0 || timeSeconds <= 0) {

                log.warn(
                        "Invalid routing data for darkStoreId={}",
                        candidate.darkStoreId()
                );

                continue;
            }

            // Filter by delivery SLA
            if (timeSeconds > geoapifyConfig.getMaxDriveSeconds()) {

                log.debug(
                        "darkStoreId={} rejected: {}s > {}s SLA",
                        candidate.darkStoreId(),
                        timeSeconds,
                        geoapifyConfig.getMaxDriveSeconds()
                );

                continue;
            }

            routableStores.add(
                    new NearestStoreResponse(
                            candidate.darkStoreId(),
                            candidate.name(),
                            candidate.airDistanceMeters(),
                            roadDistanceMeters,
                            (int) Math.ceil(timeSeconds / 60.0)
                    )
            );
        }

        if (routableStores.isEmpty()) {
            throw new NoDarkStoreAvailableException(userLat, userLng);
        }

        // STEP 4 — SORTING LOGIC

        routableStores.sort(
                Comparator
                        .comparingDouble(
                                NearestStoreResponse::roadDistanceMeters
                        )
                        .thenComparingInt(
                                NearestStoreResponse::estimatedMinutes
                        )
        );

        // STEP 5 — SMART TIEBREAKER

        NearestStoreResponse best = routableStores.get(0);

        if (routableStores.size() > 1) {

            NearestStoreResponse second = routableStores.get(1);

            boolean nearlyEqualDistance =
                    Math.abs(
                            best.roadDistanceMeters()
                                    - second.roadDistanceMeters()
                    ) <= DISTANCE_EQUALITY_THRESHOLD_METERS;

            if (nearlyEqualDistance) {

                best = best.estimatedMinutes()
                        <= second.estimatedMinutes()
                        ? best
                        : second;
            }
        }

        log.info(
                "Selected darkStoreId={} | roadDistance={}m | ETA={}min",
                best.darkStoreId(),
                best.roadDistanceMeters(),
                best.estimatedMinutes()
        );

        return best;
    }
}

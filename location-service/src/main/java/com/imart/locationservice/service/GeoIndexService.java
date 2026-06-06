package com.imart.locationservice.service;

import ch.hsr.geohash.GeoHash;
import ch.hsr.geohash.WGS84Point;
import com.imart.locationservice.dto.DarkStoreMeta;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class GeoIndexService {

    private final RedisTemplate<String, String> redisTemplate;

    @Value("${geo.dark-store-key}")
    private String darkStoreGeoKey;

    @Value("${geo.dark-store-meta-prefix}")
    private String darkStoreMetaPrefix;

    private static final int GEOHASH_PRECISION = 8;   // ~38m accuracy

    /**
     * Add dark store to Redis GEO index + store geohash in meta hash.
     * Called on startup seeding and on dark_store.created Kafka event.
     */
    public void addDarkStore(String id, String name, double lat, double lng) {
        // 1. Add to Redis GEO sorted set for GEOSEARCH
        redisTemplate.opsForGeo()
                .add(darkStoreGeoKey, new Point(lng, lat), id);

        // 2. Encode lat/lng into geohash, store in meta hash
        String geohash = GeoHash.withCharacterPrecision(lat, lng, GEOHASH_PRECISION).toBase32();
        redisTemplate.opsForHash().putAll(darkStoreMetaPrefix + id, Map.of(
                "geohash", geohash,
                "name", name
        ));

        log.debug("Added dark store to GEO index: id={}, name={}, geohash={}", id, name, geohash);
    }

    /**
     * Remove dark store from Redis GEO index and meta.
     * Called on dark_store.deactivated Kafka event.
     */
    public void removeDarkStore(String id) {
        redisTemplate.opsForGeo().remove(darkStoreGeoKey, id);
        redisTemplate.delete(darkStoreMetaPrefix + id);
        log.debug("Removed dark store from GEO index: id={}", id);
    }

    /**
     * GEOSEARCH — find nearest dark stores by air distance within radius.
     * Returns list of (darkStoreId, airDistanceMeters) sorted ASC.
     * Uses GEOSEARCH FORMULATION BY RADIUS ASC COUNT N
     */
    public List<DarkStoreMeta> findNearestCandidates(double userLat, double userLng,
                                                      double radiusKm, int count) {
        var results = redisTemplate.opsForGeo()
                .search(
                        darkStoreGeoKey,
                        GeoReference.fromCoordinate(new Point(userLng, userLat)),
                        new Distance(radiusKm, Metrics.KILOMETERS),
                        RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs()
                                .includeDistance()
                                .sortAscending()
                                .limit(count)
                );

        if (results == null) {
            return List.of();
        }

        List<DarkStoreMeta> candidates = new ArrayList<>();
        for (GeoResult<RedisGeoCommands.GeoLocation<String>> result : results) {
            String darkStoreId = result.getContent().getName();
            double airDistanceMeters = result.getDistance().getValue() * 1000; // km → meters

            DarkStoreMeta meta = getDarkStoreMeta(darkStoreId, airDistanceMeters);
            if (meta != null) {
                candidates.add(meta);
            }
        }
        return candidates;
    }

    /**
     * Fetch dark store meta from Redis hash and decode geohash → lat/lng.
     * No DB or Feign call needed — everything in Redis.
     */
    public DarkStoreMeta getDarkStoreMeta(String darkStoreId, double airDistanceMeters) {
        Map<Object, Object> meta = redisTemplate.opsForHash()
                .entries(darkStoreMetaPrefix + darkStoreId);

        if (meta.isEmpty()) {
            log.warn("No meta found in Redis for darkStoreId={}", darkStoreId);
            return null;
        }

        String geohash = (String) meta.get("geohash");
        String name = (String) meta.get("name");

        // Decode geohash → lat/lng (no DB call needed)
        WGS84Point point = GeoHash.fromGeohashString(geohash).getBoundingBoxCenter();

        return new DarkStoreMeta(
                darkStoreId,
                name,
                point.getLatitude(),
                point.getLongitude(),
                geohash,
                airDistanceMeters
        );
    }

    public long getDarkStoreCount() {
        Long size = redisTemplate.opsForZSet().size(darkStoreGeoKey);
        return size != null ? size : 0;
    }
}

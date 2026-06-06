package com.imart.locationservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

// Maps Geoapify routing API response
// Only extracting fields we need — ignoring the rest
@JsonIgnoreProperties(ignoreUnknown = true)
public record GeoapifyRouteResponse(
        List<Feature> features
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Feature(Properties properties) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Properties(
            double distance,    // road distance in meters
            double time         // drive time in seconds
    ) {}

    // Convenience methods
    public double getRoadDistanceMeters() {
        if (features == null || features.isEmpty()) return Double.MAX_VALUE;
        return features.get(0).properties().distance();
    }

    public double getTimeSeconds() {
        if (features == null || features.isEmpty()) return Double.MAX_VALUE;
        return features.get(0).properties().time();
    }
}

package com.imart.deliveryservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GeoapifyRoutingResponse(
        List<Feature> features
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Feature(
            Geometry geometry
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Geometry(
            String type,
            // List of paths, each path is a list of coordinates, each coordinate is [lng, lat]
            // MultiLineString returns List<List<List<Double>>>
            List<List<List<Double>>> coordinates
    ) {}
}

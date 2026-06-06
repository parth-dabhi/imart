package com.imart.locationservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GeoapifyRouteMatrixRequest(

        String mode,
        List<LocationPoint> sources,
        List<LocationPoint> targets,
        String type,
        String traffic
) {

    public record LocationPoint(
            List<Double> location
    ) {
    }
}
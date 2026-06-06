package com.imart.locationservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GeoapifyRouteMatrixResponse(

        List<List<RouteMatrixEntry>> sources_to_targets
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RouteMatrixEntry(
            double distance,
            double time,
            int source_index,
            int target_index
    ) {}
}

package com.imart.locationservice.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@Getter
public class GeoapifyConfig {

    @Value("${geoapify.api-key}")
    private String apiKey;

    @Value("${geoapify.base-url}")
    private String baseUrl;

    @Value("${geoapify.max-drive-seconds}")
    private int maxDriveSeconds;

    @Value("${geoapify.candidate-radius-km}")
    private double candidateRadiusKm;

    @Value("${geoapify.expanded-radius-km}")
    private double expandedRadiusKm;

    @Value("${geoapify.candidate-count}")
    private int candidateCount;

    @Bean
    public RestClient geoapifyRestClient() {
        return RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }
}

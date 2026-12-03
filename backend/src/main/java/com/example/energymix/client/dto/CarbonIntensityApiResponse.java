package com.example.energymix.client.dto;


import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * A DTO representing the carbon intensity API response
 * @param data
 */
public record CarbonIntensityApiResponse(List<Interval> data) {
    public record Interval (
        OffsetDateTime from,
        OffsetDateTime to,
        @JsonProperty("generationmix") List<SourcePercentage> generationMix
    ) {}
    public record SourcePercentage(String fuel, BigDecimal perc) {}
}

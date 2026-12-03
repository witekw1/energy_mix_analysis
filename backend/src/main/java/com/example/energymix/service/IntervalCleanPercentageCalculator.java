package com.example.energymix.service;

import com.example.energymix.client.dto.CarbonIntensityApiResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Set;

@Service
public class IntervalCleanPercentageCalculator {
    private static final Set<String> cleanSources = Set.of("nuclear", "hydro", "wind", "solar", "biomass");

    /**
     * Calculates the sum of clean energy percentages of all sources in a specified interval.
     * @param interval The interval containing the energy sources data.
     * @return The sum of clean energy source percentages.
     */
    public BigDecimal calculate(CarbonIntensityApiResponse.Interval interval) {
        BigDecimal sum = new BigDecimal(0);
        for(var source : interval.generationMix()) {
            if(cleanSources.contains(source.fuel())) {
                sum = sum.add(source.perc());
            }
        }
        return sum;
    }
}

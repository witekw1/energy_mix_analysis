package com.example.energymix.service;

import com.example.energymix.client.dto.CarbonIntensityApiResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Set;

/** Calculates the clean-energy share for one half-hour generation interval. */
@Service
public class IntervalCleanPercentageCalculator {
    private static final Set<String> cleanSources = Set.of("nuclear", "hydro", "wind", "solar", "biomass");

    /**
     * Calculates the sum of the clean energy source percentages in an interval.
     *
     * @param interval interval containing the generation-source percentages
     * @return the combined percentage for biomass, nuclear, hydro, wind, and solar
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

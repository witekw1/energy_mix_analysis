package com.example.energymix.service;

import com.example.energymix.client.CarbonIntensityClient;
import com.example.energymix.client.dto.CarbonIntensityApiResponse;
import com.example.energymix.dto.CleanestPeriodResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Optional;

/** Finds the future charging window with the highest average clean-energy share. */
@Service
public class CleanestPeriodCalculator {
    private final CarbonIntensityClient client;
    private final IntervalCleanPercentageCalculator calculator;

    /**
     * Creates a calculator using the generation API client and interval scorer.
     *
     * @param client client used to fetch the next 48 hours of generation data
     * @param calculator calculates the clean-energy share of an interval
     */
    public CleanestPeriodCalculator(CarbonIntensityClient client, IntervalCleanPercentageCalculator calculator) {
        this.client = client;
        this.calculator = calculator;
    }

    /**
     * Returns the future charging window with the highest average clean-energy share.
     *
     * @param periodLength requested window length in whole hours, from 1 to 6
     * @return the best window, or empty if the forecast is missing or not continuous enough
     */
    public Optional<CleanestPeriodResponse> getCleanestPeriod(int periodLength) {
        ZoneId ukZone = ZoneId.of("Europe/London");
        OffsetDateTime ukNow = OffsetDateTime.now(ukZone);
        OffsetDateTime slotStart = ukNow
                .withMinute((ukNow.getMinute() / 30) * 30)
                .withSecond(0)
                .withNano(0);
        if(slotStart.isBefore(ukNow)) {
            slotStart = slotStart.plusMinutes(30);
        }

        OffsetDateTime from = slotStart.withOffsetSameInstant(ZoneOffset.UTC);
        OffsetDateTime to = from.plusHours(48);

        return calculate(client.call(from, to), periodLength);
    }

    /**
     * Calculates the window with the highest average clean-energy share.
     *
     * @param response generation data returned by the Carbon Intensity API
     * @param periodLength requested window length in whole hours
     * @return the best window, or empty if the response is absent or has too few or discontinuous intervals
     */
    private Optional<CleanestPeriodResponse> calculate(CarbonIntensityApiResponse response, int periodLength) {
        if(response == null || response.data() == null) return Optional.empty();
        ArrayList<CarbonIntensityApiResponse.Interval> intervals = new ArrayList<>(response.data());
        if(intervals.size() < periodLength * 2) {
            return Optional.empty();
        }
        int bestStart = 0;
        BigDecimal tempCleanPercentage = new BigDecimal(0);
        for(int i = 0; i < 2 * periodLength; ++i) {
            if(intervals.get(i) == null || ( i > 0  && !intervals.get(i - 1).to().toInstant().equals(intervals.get(i).from().toInstant()))) return Optional.empty();
            tempCleanPercentage = tempCleanPercentage.add(calculator.calculate(intervals.get(i)));
        }
        BigDecimal bestCleanPercentage = tempCleanPercentage;
        for(int i = 2 * periodLength; i < intervals.size(); ++i) {
            if(intervals.get(i) == null || !intervals.get(i - 1).to().toInstant().equals(intervals.get(i).from().toInstant())) return Optional.empty();
            tempCleanPercentage = tempCleanPercentage
                    .subtract(calculator.calculate(intervals.get(i - 2 * periodLength)))
                    .add(calculator.calculate(intervals.get(i)));
            if(tempCleanPercentage.compareTo(bestCleanPercentage) > 0) {
                bestStart = i - 2 * periodLength + 1;
                bestCleanPercentage = tempCleanPercentage;
            }
        }
        return Optional.of(new CleanestPeriodResponse(intervals.get(bestStart).from(),
                intervals.get(bestStart + 2 * periodLength - 1).to(),
                bestCleanPercentage.divide(new BigDecimal(2 * periodLength), 2, RoundingMode.HALF_UP)
        ));
    }
}

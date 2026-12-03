package com.example.energymix.service;

import com.example.energymix.client.CarbonIntensityClient;
import com.example.energymix.client.dto.CarbonIntensityApiResponse;
import com.example.energymix.dto.CleanestPeriodResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class CleanestPeriodCalculator {
    private final CarbonIntensityClient client;
    private final IntervalCleanPercentageCalculator calculator;

    public CleanestPeriodCalculator(CarbonIntensityClient client, IntervalCleanPercentageCalculator calculator) {
        this.client = client;
        this.calculator = calculator;
    }

    /**
     * Returns the window of specified length that has the biggest average clean energy percentage.
     * @param periodLength the length of the window.
     * @return an Optional containing a CleanestPeriodResponse object with the calculated result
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
     * Calculates the window with the highest average clean energy percentage. Returns an empty Optional if any data is missing.
     * @param response Response from the Carbon Intensity API supplied by getCleanestPeriod.
     * @param periodLength the length of the window in hours.
     * @return an Optional containing a CleanestPeriodResponse object with the calculated result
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

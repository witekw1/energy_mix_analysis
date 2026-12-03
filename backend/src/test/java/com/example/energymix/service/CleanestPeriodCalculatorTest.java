package com.example.energymix.service;

import com.example.energymix.client.CarbonIntensityClient;
import com.example.energymix.client.dto.CarbonIntensityApiResponse;
import com.example.energymix.dto.CleanestPeriodResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CleanestPeriodCalculatorTest {
    private static final OffsetDateTime START = OffsetDateTime.parse("2026-01-01T00:00:00Z");

    @Mock
    private CarbonIntensityClient client;

    private CleanestPeriodCalculator cleanestPeriodCalculator;

    @BeforeEach
    void setUp() {
        cleanestPeriodCalculator = new CleanestPeriodCalculator(
                client,
                new IntervalCleanPercentageCalculator()
        );
    }

    @Test
    void selectsTheHighestAverageWindowAndReturnsItsBounds() {
        when(client.call(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(response(
                        new BigDecimal("10"),
                        new BigDecimal("100"),
                        new BigDecimal("20"),
                        new BigDecimal("90")
                ));

        Optional<CleanestPeriodResponse> result = cleanestPeriodCalculator.getCleanestPeriod(1);

        assertThat(result).isPresent();
        CleanestPeriodResponse period = result.orElseThrow();
        assertThat(period.start()).isEqualTo(START.plusMinutes(30));
        assertThat(period.end()).isEqualTo(START.plusMinutes(90));
        assertThat(period.averageClean()).isEqualByComparingTo("60.00");
    }

    @Test
    void returnsEmptyWhenTheForecastContainsAGap() {
        CarbonIntensityApiResponse response = new CarbonIntensityApiResponse(List.of(
                interval(START, new BigDecimal("25")),
                interval(START.plusMinutes(60), new BigDecimal("75"))
        ));
        when(client.call(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(response);

        Optional<CleanestPeriodResponse> result = cleanestPeriodCalculator.getCleanestPeriod(1);

        assertThat(result).isEmpty();
    }

    @Test
    void returnsEmptyWhenThereIsAGapAfterAnInitiallyValidWindow() {
        CarbonIntensityApiResponse response = new CarbonIntensityApiResponse(List.of(
                interval(START, new BigDecimal("10")),
                interval(START.plusMinutes(30), new BigDecimal("80")),
                interval(START.plusMinutes(90), new BigDecimal("100")),
                interval(START.plusMinutes(120), new BigDecimal("90"))
        ));
        when(client.call(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(response);

        Optional<CleanestPeriodResponse> result = cleanestPeriodCalculator.getCleanestPeriod(1);

        assertThat(result).isEmpty();
    }

    @Test
    void returnsEmptyWhenThereIsNotEnoughForecastData() {
        when(client.call(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(response(new BigDecimal("80")));

        Optional<CleanestPeriodResponse> result = cleanestPeriodCalculator.getCleanestPeriod(1);

        assertThat(result).isEmpty();
    }

    @Test
    void returnsEmptyWhenTheApiResponseHasNoDataList() {
        when(client.call(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(new CarbonIntensityApiResponse(null));

        Optional<CleanestPeriodResponse> result = cleanestPeriodCalculator.getCleanestPeriod(1);

        assertThat(result).isEmpty();
    }

    private static CarbonIntensityApiResponse response(BigDecimal... cleanShares) {
        List<CarbonIntensityApiResponse.Interval> intervals = java.util.stream.IntStream
                .range(0, cleanShares.length)
                .mapToObj(index -> interval(START.plusMinutes(index * 30L), cleanShares[index]))
                .toList();
        return new CarbonIntensityApiResponse(intervals);
    }

    private static CarbonIntensityApiResponse.Interval interval(OffsetDateTime from, BigDecimal cleanShare) {
        BigDecimal nonCleanShare = new BigDecimal("100").subtract(cleanShare);
        return new CarbonIntensityApiResponse.Interval(
                from,
                from.plusMinutes(30),
                List.of(
                        new CarbonIntensityApiResponse.SourcePercentage("wind", cleanShare),
                        new CarbonIntensityApiResponse.SourcePercentage("gas", nonCleanShare)
                )
        );
    }
}

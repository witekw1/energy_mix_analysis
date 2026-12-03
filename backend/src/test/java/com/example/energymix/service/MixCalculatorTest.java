package com.example.energymix.service;

import com.example.energymix.client.CarbonIntensityClient;
import com.example.energymix.client.dto.CarbonIntensityApiResponse;
import com.example.energymix.dto.EnergyMixResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MixCalculatorTest {
    private static final ZoneId UK_ZONE = ZoneId.of("Europe/London");

    @Mock
    private CarbonIntensityClient client;

    @InjectMocks
    private MixCalculator calculator;

    @Test
    void averagesFuelSharesAcrossAllIntervalsAndCountsBiomassAsClean() {
        LocalDate today = LocalDate.now(UK_ZONE);
        LocalDate tomorrow = today.plusDays(1);
        LocalDate dayAfterTomorrow = today.plusDays(2);

        when(client.call(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(
                        response(today, List.of(
                                mix(source("wind", "60"), source("gas", "40")),
                                mix(source("biomass", "20"), source("solar", "30"), source("gas", "50"))
                        )),
                        response(tomorrow, List.of(mix(source("gas", "100")))),
                        response(dayAfterTomorrow, List.of(mix(source("gas", "100"))))
                );

        EnergyMixResponse result = calculator.getNextThreeDays();

        assertThat(result.days()).hasSize(3);
        EnergyMixResponse.DailyMix todayMix = result.days().getFirst();
        assertThat(todayMix.date()).isEqualTo(today);
        assertThat(todayMix.intervalsAvailable()).isEqualTo(2);
        assertThat(todayMix.cleanShare()).isEqualByComparingTo("55.00");

        Map<String, BigDecimal> sharesByFuel = todayMix.sources().stream()
                .collect(Collectors.toMap(
                        EnergyMixResponse.FuelShare::fuel,
                        EnergyMixResponse.FuelShare::percentage
                ));
        assertThat(sharesByFuel)
                .containsEntry("wind", new BigDecimal("30.00"))
                .containsEntry("biomass", new BigDecimal("10.00"))
                .containsEntry("solar", new BigDecimal("15.00"))
                .containsEntry("gas", new BigDecimal("45.00"));

        verify(client).call(
                today.atStartOfDay(UK_ZONE).toOffsetDateTime(),
                tomorrow.atStartOfDay(UK_ZONE).toOffsetDateTime()
        );
        verify(client).call(
                tomorrow.atStartOfDay(UK_ZONE).toOffsetDateTime(),
                dayAfterTomorrow.atStartOfDay(UK_ZONE).toOffsetDateTime()
        );
        verify(client).call(
                dayAfterTomorrow.atStartOfDay(UK_ZONE).toOffsetDateTime(),
                dayAfterTomorrow.plusDays(1).atStartOfDay(UK_ZONE).toOffsetDateTime()
        );
    }

    @Test
    void averagesOnlyAvailableIntervalsAndReportsTheirCount() {
        LocalDate today = LocalDate.now(UK_ZONE);
        LocalDate tomorrow = today.plusDays(1);
        LocalDate dayAfterTomorrow = today.plusDays(2);

        when(client.call(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(
                        response(today, List.of(mix(source("wind", "75"), source("gas", "25")))),
                        response(tomorrow, List.of(mix(source("gas", "100")))),
                        response(dayAfterTomorrow, List.of(mix(source("gas", "100"))))
                );

        EnergyMixResponse result = calculator.getNextThreeDays();

        EnergyMixResponse.DailyMix todayMix = result.days().getFirst();
        assertThat(todayMix.intervalsAvailable()).isEqualTo(1);
        assertThat(todayMix.cleanShare()).isEqualByComparingTo("75.00");
        assertThat(todayMix.sources())
                .contains(new EnergyMixResponse.FuelShare("wind", new BigDecimal("75.00")))
                .contains(new EnergyMixResponse.FuelShare("gas", new BigDecimal("25.00")));
    }

    @Test
    void leavesAnEmptyDayAsNullInTheResult() {
        LocalDate today = LocalDate.now(UK_ZONE);
        LocalDate tomorrow = today.plusDays(1);

        when(client.call(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(
                        response(today, List.of(mix(source("wind", "75"), source("gas", "25")))),
                        response(tomorrow, List.of(mix(source("wind", "60"), source("gas", "40")))),
                        new CarbonIntensityApiResponse(List.of())
                );

        EnergyMixResponse result = calculator.getNextThreeDays();

        assertThat(result.days()).hasSize(3);
        assertThat(result.days().get(0)).isNotNull();
        assertThat(result.days().get(1)).isNotNull();
        assertThat(result.days().get(2)).isNull();
    }

    @Test
    void continuesCalculatingAfterAnEmptyMiddleDay() {
        LocalDate today = LocalDate.now(UK_ZONE);
        LocalDate tomorrow = today.plusDays(1);
        LocalDate dayAfterTomorrow = today.plusDays(2);

        when(client.call(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(
                        response(today, List.of(mix(source("wind", "75"), source("gas", "25")))),
                        new CarbonIntensityApiResponse(List.of()),
                        response(dayAfterTomorrow, List.of(mix(source("solar", "40"), source("gas", "60"))))
                );

        EnergyMixResponse result = calculator.getNextThreeDays();

        assertThat(result.days()).hasSize(3);
        assertThat(result.days().get(0).date()).isEqualTo(today);
        assertThat(result.days().get(1)).isNull();
        assertThat(result.days().get(2).date()).isEqualTo(dayAfterTomorrow);
        assertThat(result.days().get(2).cleanShare()).isEqualByComparingTo("40.00");
    }

    private static CarbonIntensityApiResponse response(
            LocalDate date,
            List<List<CarbonIntensityApiResponse.SourcePercentage>> slotMixes
    ) {
        OffsetDateTime dayStart = date.atStartOfDay(UK_ZONE).toOffsetDateTime();
        List<CarbonIntensityApiResponse.Interval> intervals = java.util.stream.IntStream
                .range(0, slotMixes.size())
                .mapToObj(index -> {
                    OffsetDateTime from = dayStart.plusMinutes(index * 30L);
                    return new CarbonIntensityApiResponse.Interval(
                            from,
                            from.plusMinutes(30),
                            slotMixes.get(index)
                    );
                })
                .toList();
        return new CarbonIntensityApiResponse(intervals);
    }

    private static List<CarbonIntensityApiResponse.SourcePercentage> mix(
            CarbonIntensityApiResponse.SourcePercentage... sources
    ) {
        return List.of(sources);
    }

    private static CarbonIntensityApiResponse.SourcePercentage source(String fuel, String percentage) {
        return new CarbonIntensityApiResponse.SourcePercentage(fuel, new BigDecimal(percentage));
    }
}

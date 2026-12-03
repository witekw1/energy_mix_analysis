package com.example.energymix.service;

import com.example.energymix.client.CarbonIntensityClient;
import com.example.energymix.client.dto.CarbonIntensityApiResponse;
import com.example.energymix.dto.CleanestPeriodResponse;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class CleanestPeriodCalculator {
    private final CarbonIntensityClient client;
    private static final Set<String> cleanSources = Set.of("nuclear", "hydro", "wind", "solar", "biomass");

    public CleanestPeriodCalculator(CarbonIntensityClient client) {
        this.client = client;
    }

    CleanestPeriodResponse getCleanestPeriod() {
        ZoneId ukZone = ZoneId.of("Europe/London");
        LocalDate ukToday = LocalDate.now(ukZone);
        OffsetDateTime day1 = ukToday.atStartOfDay(ukZone).toOffsetDateTime();
        OffsetDateTime day2 = ukToday.plusDays(1).atStartOfDay(ukZone).toOffsetDateTime();
        OffsetDateTime day3 = ukToday.plusDays(2).atStartOfDay(ukZone).toOffsetDateTime();

        CarbonIntensityApiResponse raw1 = client.call(day1, day2);
        CarbonIntensityApiResponse raw2 = client.call(day1, day3);
        return calculate(List.of(raw1, raw2));
    }

    private CleanestPeriodResponse calculate(List<CarbonIntensityApiResponse> responses) {
        ArrayList<CarbonIntensityApiResponse.Interval> intervalsJoined = new ArrayList<>(responses.getFirst.data());
        var intervals2 = new ArrayList<>(responses.get(1).data());
        intervalsJoined.addAll(intervals2);
    }
}

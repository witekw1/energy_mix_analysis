package com.example.energymix.service;

import com.example.energymix.client.CarbonIntensityClient;
import com.example.energymix.client.dto.CarbonIntensityApiResponse;
import com.example.energymix.dto.EnergyMixResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;


/** Retrieves and calculates daily energy-mix summaries for Great Britain. */
@Service
public class MixCalculator {
    private final CarbonIntensityClient client;
    private static final Set<String> cleanSources = Set.of("nuclear", "hydro", "wind", "solar", "biomass");

    /**
     * Creates a calculator that retrieves generation data from the external API.
     *
     * @param client client used to request Carbon Intensity generation data
     */
    public MixCalculator(CarbonIntensityClient client) {
        this.client = client;
    }

    /**
     * Returns average source shares for today and the next two UK calendar days.
     *
     * @return energy-mix summaries, with a {@code null} entry for a day with no API data
     */
    public EnergyMixResponse getNextThreeDays() {
        ZoneId ukZone = ZoneId.of("Europe/London");
        LocalDate ukToday = LocalDate.now(ukZone);
        OffsetDateTime day1 = ukToday.atStartOfDay(ukZone).toOffsetDateTime();
        OffsetDateTime day2 = ukToday.plusDays(1).atStartOfDay(ukZone).toOffsetDateTime();
        OffsetDateTime day3 = ukToday.plusDays(2).atStartOfDay(ukZone).toOffsetDateTime();
        OffsetDateTime day4 = ukToday.plusDays(3).atStartOfDay(ukZone).toOffsetDateTime();
        CarbonIntensityApiResponse raw1 = client.call(day1, day2);
        CarbonIntensityApiResponse raw2 = client.call(day2, day3);
        CarbonIntensityApiResponse raw3 = client.call(day3, day4);
        return calculate(List.of(raw1, raw2, raw3));
    }

    /**
     * Calculates daily averages from the API responses.
     *
     * @param responses one API response for each requested day
     * @return a response containing one summary per requested day; a summary is {@code null} when that day's data is unavailable
     */
    private EnergyMixResponse calculate(List<CarbonIntensityApiResponse> responses) {
        List<EnergyMixResponse.DailyMix> dailyMixes = new ArrayList<>();
        for (var response: responses) {
            if(response == null || response.data() == null || response.data().isEmpty()) {
                dailyMixes.add(null);
                continue;
            }
            LocalDate date = response.data().getFirst().from().atZoneSameInstant(ZoneId.of("Europe/London")).toLocalDate();
            BigDecimal clean = new BigDecimal(0);
            HashMap<String, BigDecimal> sourcesMap = new HashMap<>();
            for (var interval: response.data()) {
                for (var source: interval.generationMix()) {
                    if (cleanSources.contains(source.fuel())) {
                        clean = clean.add(source.perc());
                    }
                    if(sourcesMap.containsKey(source.fuel())) {
                        sourcesMap.replace(source.fuel(), sourcesMap.get(source.fuel()).add(source.perc()));
                    } else {
                        sourcesMap.put(source.fuel(), source.perc());
                    }
                }
            }
            clean = clean.divide(new BigDecimal(response.data().size()), 2, RoundingMode.HALF_UP);
            List<EnergyMixResponse.FuelShare> sources = sourcesMap
                    .entrySet()
                    .stream()
                    .map( e -> new EnergyMixResponse.FuelShare(e.getKey(), e.getValue().divide(new BigDecimal(response.data().size()), 2, RoundingMode.HALF_UP)))
                    .toList();
            dailyMixes.add(new EnergyMixResponse.DailyMix(date, sources, clean, response.data().size()));
        }
        return new EnergyMixResponse(dailyMixes);
    }
}

package com.example.energymix.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record EnergyMixResponse(List<DailyMix> days) {
    public record DailyMix(
            LocalDate date,
            List<FuelShare> sources,
            BigDecimal cleanShare,
            int intervalsAvailable
    )  {}
    public record FuelShare(String fuel, BigDecimal percentage) {}
}

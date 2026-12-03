package com.example.energymix.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CleanestPeriodResponse(OffsetDateTime start, OffsetDateTime end, BigDecimal averageClean) {
}

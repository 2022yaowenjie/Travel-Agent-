package com.example.travelagent.integration.railway;

import java.math.BigDecimal;

public record TransportOption(
        String direction,
        String trainNumber,
        String departureStation,
        String arrivalStation,
        String departureTime,
        String arrivalTime,
        String duration,
        String seatType,
        String availability,
        String displayedPrice,
        BigDecimal unitPrice,
        int travelers,
        BigDecimal totalPrice,
        String sourceUrl
) {
}

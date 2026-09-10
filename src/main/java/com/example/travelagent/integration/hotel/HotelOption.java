package com.example.travelagent.integration.hotel;

import java.math.BigDecimal;

public record HotelOption(
        String hotelName,
        String roomType,
        BigDecimal displayedPrice,
        String displayedPriceType,
        int nights,
        int rooms,
        BigDecimal totalPrice,
        String currency,
        String sourceUrl
) {
}

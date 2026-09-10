package com.example.travelagent.integration.hotel;

import java.time.LocalDate;

public interface HotelPriceProvider {

    HotelSearchResult search(
            String city,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            int guests,
            int rooms
    );
}

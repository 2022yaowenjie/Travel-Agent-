package com.example.travelagent.integration.railway;

import java.time.LocalDate;

public interface RailwayPriceProvider {

    RoundTripTransportResult searchRoundTrip(
            String origin,
            String destination,
            LocalDate departureDate,
            LocalDate returnDate,
            int travelers,
            String seatType
    );
}

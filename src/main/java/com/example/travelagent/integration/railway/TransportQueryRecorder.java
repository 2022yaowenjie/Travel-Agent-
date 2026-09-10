package com.example.travelagent.integration.railway;

import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class TransportQueryRecorder {

    private final ThreadLocal<RoundTripTransportResult> latestResult = new ThreadLocal<>();

    public void record(RoundTripTransportResult result) {
        latestResult.set(result);
    }

    public void clear() {
        latestResult.remove();
    }

    public Optional<RoundTripTransportResult> take() {
        RoundTripTransportResult result = latestResult.get();
        latestResult.remove();
        return Optional.ofNullable(result);
    }
}

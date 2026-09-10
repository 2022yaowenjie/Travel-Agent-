package com.example.travelagent.integration.railway;

import java.time.LocalDateTime;
import java.util.List;

public record RoundTripTransportResult(
        boolean available,
        String source,
        String notice,
        LocalDateTime queriedAt,
        List<TransportOption> outboundOptions,
        List<TransportOption> returnOptions,
        boolean containsExactNumericPrice,
        String rawContent
) {
    public RoundTripTransportResult {
        outboundOptions = outboundOptions == null ? List.of() : List.copyOf(outboundOptions);
        returnOptions = returnOptions == null ? List.of() : List.copyOf(returnOptions);
    }

    public static RoundTripTransportResult unavailable(String notice) {
        return new RoundTripTransportResult(false, "美团旅行 Skill", notice,
                LocalDateTime.now(), List.of(), List.of(), false, "");
    }
}

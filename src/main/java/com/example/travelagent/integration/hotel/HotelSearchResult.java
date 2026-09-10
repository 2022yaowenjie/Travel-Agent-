package com.example.travelagent.integration.hotel;

import java.time.LocalDateTime;
import java.util.List;

public record HotelSearchResult(
        boolean available,
        String source,
        String notice,
        LocalDateTime queriedAt,
        List<HotelOption> options,
        boolean containsExactNumericPrice,
        String rawContent
) {
    public HotelSearchResult {
        options = options == null ? List.of() : List.copyOf(options);
    }

    public static HotelSearchResult unavailable(String notice) {
        return new HotelSearchResult(false, "美团旅行 Skill", notice,
                LocalDateTime.now(), List.of(), false, "");
    }
}

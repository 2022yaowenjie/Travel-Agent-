package com.example.travelagent.integration.place;

import java.time.LocalDateTime;
import java.util.List;

public record PlaceSearchResult(
        boolean available,
        String source,
        String query,
        String notice,
        LocalDateTime queriedAt,
        List<PlaceCandidate> places,
        String rawContent
) {
    public PlaceSearchResult {
        places = places == null ? List.of() : List.copyOf(places);
    }

    public static PlaceSearchResult unavailable(String query, String notice) {
        return new PlaceSearchResult(false, "美团旅行 Skill", query, notice,
                LocalDateTime.now(), List.of(), "");
    }
}

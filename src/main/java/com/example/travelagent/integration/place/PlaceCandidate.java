package com.example.travelagent.integration.place;

import java.util.List;

public record PlaceCandidate(
        String name,
        List<String> tags,
        String recommendationReason,
        int mentionCount,
        List<String> sourceUrls,
        boolean locationVerified
) {
    public PlaceCandidate {
        tags = tags == null ? List.of() : List.copyOf(tags);
        sourceUrls = sourceUrls == null ? List.of() : List.copyOf(sourceUrls);
    }
}

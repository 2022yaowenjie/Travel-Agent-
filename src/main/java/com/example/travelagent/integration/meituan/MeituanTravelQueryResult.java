package com.example.travelagent.integration.meituan;

public record MeituanTravelQueryResult(
        boolean available,
        String query,
        String content,
        boolean containsExactNumericPrice,
        String notice
) {
    public static MeituanTravelQueryResult unavailable(String query, String notice) {
        return new MeituanTravelQueryResult(false, query, "", false, notice);
    }
}

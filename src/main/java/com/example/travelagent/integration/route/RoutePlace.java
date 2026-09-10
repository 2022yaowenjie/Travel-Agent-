package com.example.travelagent.integration.route;

public record RoutePlace(
        String poiId,
        String name,
        String address,
        String location,
        String cityCode,
        String adCode
) {
}

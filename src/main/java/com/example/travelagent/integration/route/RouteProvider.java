package com.example.travelagent.integration.route;

public interface RouteProvider {

    RouteSearchResult route(String city, String origin, String destination, String transportMode);
}

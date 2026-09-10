package com.example.travelagent.integration.place;

public interface PlaceProvider {

    PlaceSearchResult search(String city, String keyword);
}

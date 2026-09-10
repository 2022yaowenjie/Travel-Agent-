package com.example.travelagent.integration.amap;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "amap-web-service", url = "${amap.base-url}")
public interface AmapClient {

    @GetMapping("/v3/place/text")
    JsonNode searchPoi(@RequestParam String key,
                       @RequestParam String keywords,
                       @RequestParam String city,
                       @RequestParam boolean citylimit,
                       @RequestParam int offset,
                       @RequestParam int page,
                       @RequestParam String extensions);

    @GetMapping("/v3/config/district")
    JsonNode searchDistrict(@RequestParam String key,
                            @RequestParam String keywords,
                            @RequestParam int subdistrict,
                            @RequestParam String extensions);

    @GetMapping("/v3/weather/weatherInfo")
    JsonNode weather(@RequestParam String key,
                     @RequestParam String city,
                     @RequestParam String extensions);

    @GetMapping("/v5/direction/walking")
    JsonNode walking(@RequestParam String key,
                     @RequestParam String origin,
                     @RequestParam String destination,
                     @RequestParam(name = "origin_id", required = false) String originId,
                     @RequestParam(name = "destination_id", required = false) String destinationId,
                     @RequestParam(name = "show_fields") String showFields);

    @GetMapping("/v5/direction/driving")
    JsonNode driving(@RequestParam String key,
                     @RequestParam String origin,
                     @RequestParam String destination,
                     @RequestParam(name = "origin_id", required = false) String originId,
                     @RequestParam(name = "destination_id", required = false) String destinationId,
                     @RequestParam int strategy,
                     @RequestParam(name = "show_fields") String showFields);

    @GetMapping("/v5/direction/transit/integrated")
    JsonNode transit(@RequestParam String key,
                     @RequestParam String origin,
                     @RequestParam String destination,
                     @RequestParam(name = "originpoi", required = false) String originPoi,
                     @RequestParam(name = "destinationpoi", required = false) String destinationPoi,
                     @RequestParam String city1,
                     @RequestParam String city2,
                     @RequestParam int strategy,
                     @RequestParam(name = "show_fields") String showFields);

    @GetMapping("/v5/direction/bicycling")
    JsonNode bicycling(@RequestParam String key,
                       @RequestParam String origin,
                       @RequestParam String destination,
                       @RequestParam(name = "show_fields") String showFields);
}

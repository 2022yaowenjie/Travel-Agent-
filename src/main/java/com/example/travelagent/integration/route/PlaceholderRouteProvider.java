package com.example.travelagent.integration.route;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "travel.route", name = "mode",
        havingValue = "placeholder", matchIfMissing = true)
public class PlaceholderRouteProvider implements RouteProvider {

    @Override
    public RouteSearchResult route(String city, String origin, String destination, String transportMode) {
        return RouteSearchResult.unavailable(transportMode,
                "高德路线查询尚未启用，请配置Web服务Key；不得编造距离和耗时。");
    }
}

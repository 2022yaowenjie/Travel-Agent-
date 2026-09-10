package com.example.travelagent.integration.route;

import com.example.travelagent.integration.amap.AmapClient;
import com.example.travelagent.integration.amap.AmapProperties;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.example.travelagent.integration.amap.AmapResponseSupport.flexibleText;
import static com.example.travelagent.integration.amap.AmapResponseSupport.longValue;
import static com.example.travelagent.integration.amap.AmapResponseSupport.requireSuccess;

@Service
@ConditionalOnProperty(prefix = "travel.route", name = "mode", havingValue = "amap")
public class AmapRouteProvider implements RouteProvider {

    private final AmapClient amapClient;
    private final AmapProperties properties;

    public AmapRouteProvider(AmapClient amapClient, AmapProperties properties) {
        this.amapClient = amapClient;
        this.properties = properties;
    }

    @Override
    public RouteSearchResult route(String city, String origin, String destination, String transportMode) {
        String mode = normalizeMode(transportMode);
        if (!properties.configured()) {
            return RouteSearchResult.unavailable(mode,
                    "尚未配置高德Web服务Key，请在application-local.yml的amap.key中填写。");
        }

        try {
            RoutePlace originPoi = resolvePoi(city, origin);
            RoutePlace destinationPoi = resolvePoi(city, destination);
            JsonNode response = requestRoute(mode, originPoi, destinationPoi, city);
            requireSuccess(response, "高德路线规划");

            JsonNode path = firstPath(response.path("route"));
            if (path.isMissingNode() || path.isNull()) {
                return RouteSearchResult.unavailable(mode, "高德没有返回可用路线，不得编造距离和耗时。");
            }
            long distance = longValue(path, "distance");
            long duration = longValue(path, "duration");
            if (duration == 0L) duration = longValue(path.path("cost"), "duration");

            List<String> instructions = new ArrayList<>();
            collectInstructions(path, instructions);
            return new RouteSearchResult(true, "高德地图Web服务", "距离和耗时来自高德；"
                    + "市内交通费用不计入本项目核心预算。", LocalDateTime.now(), mode,
                    originPoi, destinationPoi, distance, duration,
                    instructions.stream().distinct().limit(12).toList());
        } catch (RuntimeException ex) {
            return RouteSearchResult.unavailable(mode, safeFailure(ex));
        }
    }

    private RoutePlace resolvePoi(String city, String keyword) {
        JsonNode response = amapClient.searchPoi(properties.key(), keyword, city,
                true, 10, 1, "all");
        requireSuccess(response, "高德POI搜索");
        JsonNode pois = response.path("pois");
        if (!pois.isArray() || pois.isEmpty()) {
            throw new IllegalStateException("高德未找到地点：“" + keyword + "”");
        }
        JsonNode poi = pois.get(0);
        String location = poi.path("location").asText();
        if (location == null || !location.contains(",")) {
            throw new IllegalStateException("高德地点缺少坐标：“" + keyword + "”");
        }
        return new RoutePlace(poi.path("id").asText(), poi.path("name").asText(keyword),
                flexibleText(poi.path("address")), location,
                flexibleText(poi.path("citycode")), poi.path("adcode").asText());
    }

    private JsonNode requestRoute(String mode, RoutePlace origin, RoutePlace destination, String city) {
        return switch (mode) {
            case "walking" -> amapClient.walking(properties.key(), origin.location(), destination.location(),
                    origin.poiId(), destination.poiId(), "cost,navi");
            case "driving" -> amapClient.driving(properties.key(), origin.location(), destination.location(),
                    origin.poiId(), destination.poiId(), 32, "cost,navi");
            case "cycling" -> amapClient.bicycling(properties.key(), origin.location(),
                    destination.location(), "cost,navi");
            case "transit" -> amapClient.transit(properties.key(), origin.location(), destination.location(),
                    origin.poiId(), destination.poiId(), cityCode(origin, city), cityCode(destination, city),
                    0, "cost");
            default -> throw new IllegalArgumentException("不支持的交通方式：" + mode);
        };
    }

    private String cityCode(RoutePlace place, String city) {
        if (place.cityCode() != null && !place.cityCode().isBlank()) return place.cityCode();
        JsonNode response = amapClient.searchDistrict(properties.key(), city, 0, "base");
        requireSuccess(response, "高德行政区查询");
        JsonNode districts = response.path("districts");
        if (!districts.isArray() || districts.isEmpty()) {
            throw new IllegalStateException("高德未找到城市编码：“" + city + "”");
        }
        String code = flexibleText(districts.get(0).path("citycode"));
        if (code.isBlank()) throw new IllegalStateException("高德没有返回城市编码：“" + city + "”");
        return code;
    }

    private JsonNode firstPath(JsonNode route) {
        JsonNode paths = route.path("paths");
        if (paths.isArray() && !paths.isEmpty()) return paths.get(0);
        JsonNode transits = route.path("transits");
        if (transits.isArray() && !transits.isEmpty()) return transits.get(0);
        return route.path("missing");
    }

    private void collectInstructions(JsonNode node, List<String> result) {
        if (node == null || result.size() >= 12) return;
        if (node.isObject()) {
            String instruction = node.path("instruction").asText();
            if (!instruction.isBlank()) result.add(instruction);
            String busName = node.path("name").asText();
            if (node.has("busstops") && !busName.isBlank()) result.add("乘坐" + busName);
            node.elements().forEachRemaining(child -> collectInstructions(child, result));
        } else if (node.isArray()) {
            node.elements().forEachRemaining(child -> collectInstructions(child, result));
        }
    }

    private String normalizeMode(String mode) {
        if (mode == null || mode.isBlank()) return "transit";
        String value = mode.trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "walk", "walking", "步行" -> "walking";
            case "drive", "driving", "驾车", "开车" -> "driving";
            case "bike", "bicycle", "bicycling", "cycling", "骑行" -> "cycling";
            case "bus", "metro", "subway", "transit", "公交", "地铁", "公共交通" -> "transit";
            default -> throw new IllegalArgumentException("不支持的交通方式：" + mode);
        };
    }

    private String safeFailure(RuntimeException ex) {
        if (ex instanceof IllegalArgumentException || ex instanceof IllegalStateException) {
            return ex.getMessage() + "；不得编造路线结果。";
        }
        return "高德路线服务调用失败（" + ex.getClass().getSimpleName()
                + "），请检查Key、额度或网络；不得编造路线结果。";
    }
}

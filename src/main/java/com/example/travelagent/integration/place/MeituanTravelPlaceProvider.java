package com.example.travelagent.integration.place;

import com.example.travelagent.integration.meituan.MeituanTravelCliClient;
import com.example.travelagent.integration.meituan.MeituanTravelQueryResult;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MeituanTravelPlaceProvider implements PlaceProvider {

    private final MeituanTravelCliClient client;

    public MeituanTravelPlaceProvider(MeituanTravelCliClient client) {
        this.client = client;
    }

    @Override
    public PlaceSearchResult search(String city, String keyword) {
        String interest = keyword == null || keyword.isBlank() ? "旅游景点" : keyword.trim();
        String query = "请推荐" + city.trim() + "适合“" + interest
                + "”的旅游景点，返回景点名称、推荐理由、评分、位置和详情链接。";
        MeituanTravelQueryResult result = client.query(city, query, query);
        if (!result.available()) {
            return PlaceSearchResult.unavailable(query, result.notice());
        }
        return new PlaceSearchResult(true, "美团旅行 Skill", query,
                result.notice() + "候选景点仍需通过高德 POI 搜索核验后再规划路线。",
                LocalDateTime.now(), List.of(), result.content());
    }
}

package com.example.travelagent.integration.hotel;

import com.example.travelagent.integration.meituan.MeituanTravelCliClient;
import com.example.travelagent.integration.meituan.MeituanTravelQueryResult;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class MeituanTravelHotelProvider implements HotelPriceProvider {

    private final MeituanTravelCliClient client;

    public MeituanTravelHotelProvider(MeituanTravelCliClient client) {
        this.client = client;
    }

    @Override
    public HotelSearchResult search(String city, LocalDate checkInDate, LocalDate checkOutDate,
                                    int guests, int rooms) {
        long nights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);
        String query = "请查询" + city.trim() + "酒店：" + checkInDate + "入住，"
                + checkOutDate + "退房，共" + nights + "晚，" + guests + "位住客、"
                + rooms + "间房。返回酒店名、房型、每晚价格、总价、评分和预订链接。";
        MeituanTravelQueryResult result = client.query(city, query, query);
        if (!result.available()) {
            return HotelSearchResult.unavailable(result.notice());
        }
        String notice = result.notice() + (result.containsExactNumericPrice()
                ? "正文中包含明确数字价格，只能按原文标注的每晚价或总价使用。"
                : "正文中没有识别到明确数字价格，可能为脱敏价格，核心预算暂不完整。");
        return new HotelSearchResult(true, "美团旅行 Skill", notice,
                LocalDateTime.now(), List.of(), result.containsExactNumericPrice(), result.content());
    }
}

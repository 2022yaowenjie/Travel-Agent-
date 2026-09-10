package com.example.travelagent.integration.railway;

import com.example.travelagent.integration.meituan.MeituanTravelCliClient;
import com.example.travelagent.integration.meituan.MeituanTravelQueryResult;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class MeituanTravelTransportProvider implements RailwayPriceProvider {

    private final MeituanTravelCliClient client;
    private final MeituanTransportParser parser;
    private final TransportQueryRecorder recorder;

    public MeituanTravelTransportProvider(MeituanTravelCliClient client,
                                          MeituanTransportParser parser,
                                          TransportQueryRecorder recorder) {
        this.client = client;
        this.parser = parser;
        this.recorder = recorder;
    }

    @Override
    public RoundTripTransportResult searchRoundTrip(String origin, String destination,
                                                     LocalDate departureDate, LocalDate returnDate,
                                                     int travelers, String seatType) {
        String actualSeatType = seatType == null || seatType.isBlank() ? "二等座" : seatType.trim();
        LegResult outbound = searchLeg("去程", origin.trim(), destination.trim(), departureDate,
                travelers, actualSeatType);
        LegResult inbound = searchLeg("返程", destination.trim(), origin.trim(), returnDate,
                travelers, actualSeatType);

        boolean available = outbound.available() || inbound.available();
        boolean containsExactPrice = outbound.options().stream().anyMatch(option -> option.unitPrice() != null)
                || inbound.options().stream().anyMatch(option -> option.unitPrice() != null);
        String notice = "去程：" + outbound.notice() + "；返程：" + inbound.notice() + "。"
                + (containsExactPrice
                ? "只有 unitPrice 不为空的明确数字票价可以参与核心预算计算。"
                : "没有解析到可用于计算的明确数字票价，核心预算暂不完整；displayedPrice 中的脱敏价格仅供展示。");
        String rawContent = "## 去程美团原始结果\n" + outbound.rawContent()
                + "\n\n## 返程美团原始结果\n" + inbound.rawContent();

        RoundTripTransportResult result = new RoundTripTransportResult(
                available, "美团旅行 Skill", notice, LocalDateTime.now(),
                outbound.options(), inbound.options(), containsExactPrice, rawContent);
        recorder.record(result);
        return result;
    }

    private LegResult searchLeg(String direction, String origin, String destination,
                                LocalDate date, int travelers, String seatType) {
        String query = detailedQuery(direction, origin, destination, date, travelers, seatType, false);
        MeituanTravelQueryResult first = client.query(origin, query, query);
        if (!first.available()) {
            return new LegResult(false, List.of(), first.notice(), "查询失败：" + first.notice());
        }

        List<TransportOption> options = parser.parse(first.content(), direction, origin, destination,
                seatType, travelers);
        if (!options.isEmpty()) {
            return new LegResult(true, options, "已取得并解析到 " + options.size() + " 个车次。", first.content());
        }

        String retryQuery = detailedQuery(direction, origin, destination, date, travelers, seatType, true);
        MeituanTravelQueryResult retry = client.query(origin, retryQuery, retryQuery);
        String combinedContent = "### 首次查询\n" + first.content();
        if (!retry.available()) {
            return new LegResult(true, List.of(),
                    "首次结果没有车次号，自动重试失败：" + retry.notice(),
                    combinedContent + "\n\n### 自动重试\n查询失败：" + retry.notice());
        }

        options = parser.parse(retry.content(), direction, origin, destination, seatType, travelers);
        combinedContent += "\n\n### 自动重试\n" + retry.content();
        String notice = options.isEmpty()
                ? "两次查询均成功，但美团正文仍未返回可识别的车次号。"
                : "首次结果没有车次号，自动重试后解析到 " + options.size() + " 个车次。";
        return new LegResult(true, options, notice, combinedContent);
    }

    private String detailedQuery(String direction, String origin, String destination,
                                 LocalDate date, int travelers, String seatType, boolean retry) {
        String base = "仅查询" + direction + "火车票：" + date + "，从" + origin + "到" + destination
                + "，" + travelers + "位成人，优先高铁" + seatType + "。"
                + "请逐个列出真实可查询到的车次号、出发站、到达站、出发时间、到达时间、耗时、"
                + "余票状态、每人票价和详情链接。价格即使是￥4XX等脱敏形式也必须原样保留，不得猜测。";
        if (!retry) return base;
        return base + "上一次响应没有车次号。本次不要只给早班、午班等概括方案，"
                + "请用Markdown表格返回，至少包含车次、出发时间、到达时间和票价列；"
                + "如果后端确实没有这些数据，请明确说明没有数据。";
    }

    private record LegResult(boolean available, List<TransportOption> options,
                             String notice, String rawContent) {
        private LegResult {
            options = options == null ? List.of() : List.copyOf(options);
            notice = notice == null ? "" : notice;
            rawContent = rawContent == null ? "" : rawContent;
        }
    }
}

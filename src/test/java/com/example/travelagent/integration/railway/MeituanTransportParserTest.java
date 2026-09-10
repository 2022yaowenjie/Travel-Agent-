package com.example.travelagent.integration.railway;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MeituanTransportParserTest {

    private final MeituanTransportParser parser = new MeituanTransportParser();

    @Test
    void parsesRowOrientedTrainTableAndExactPrice() {
        String markdown = """
                | 车次 | 出发站 | 到达站 | 出发时间 | 到达时间 | 耗时 | 余票 | 二等座价格 | 详情 |
                |---|---|---|---|---|---|---|---|---|
                | G7315 | 上海虹桥站 | 杭州东站 | 08:00 | 08:59 | 59分钟 | 有票 | ￥73.00 | [预订](https://example.test/G7315) |
                """;

        var options = parser.parse(markdown, "去程", "上海", "杭州", "二等座", 2);

        assertThat(options).hasSize(1);
        TransportOption option = options.getFirst();
        assertThat(option.direction()).isEqualTo("去程");
        assertThat(option.trainNumber()).isEqualTo("G7315");
        assertThat(option.departureStation()).isEqualTo("上海虹桥站");
        assertThat(option.arrivalStation()).isEqualTo("杭州东站");
        assertThat(option.departureTime()).isEqualTo("08:00");
        assertThat(option.arrivalTime()).isEqualTo("08:59");
        assertThat(option.displayedPrice()).isEqualTo("￥73.00");
        assertThat(option.unitPrice()).isEqualByComparingTo("73.00");
        assertThat(option.totalPrice()).isEqualByComparingTo("146.00");
        assertThat(option.sourceUrl()).isEqualTo("https://example.test/G7315");
    }

    @Test
    void preservesMaskedPriceButDoesNotTurnItIntoANumber() {
        String markdown = "G1234 上海虹桥站 08:10 → 杭州东站 09:05，二等座有票，价格￥4XX";

        TransportOption option = parser.parse(markdown, "去程", "上海", "杭州", "二等座", 1)
                .getFirst();

        assertThat(option.displayedPrice()).isEqualTo("￥4XX");
        assertThat(option.unitPrice()).isNull();
        assertThat(option.totalPrice()).isNull();
    }

    @Test
    void parsesTransposedComparisonTable() {
        String markdown = """
                | 项目 | G7315 | D3125 |
                |:---:|:---:|:---:|
                | 出发站 | 上海虹桥站 | 上海虹桥站 |
                | 到达站 | 杭州东站 | 杭州东站 |
                | 出发时间 | 08:00 | 09:10 |
                | 到达时间 | 08:59 | 10:05 |
                | 总耗时 | 59分钟 | 55分钟 |
                | 余票 | 有票 | 候补 |
                | 价格 | ￥73 | ￥4XX |
                """;

        var options = parser.parse(markdown, "去程", "上海", "杭州", "二等座", 1);

        assertThat(options).extracting(TransportOption::trainNumber)
                .containsExactly("G7315", "D3125");
        assertThat(options.getFirst().unitPrice()).isEqualByComparingTo("73");
        assertThat(options.get(1).displayedPrice()).isEqualTo("￥4XX");
        assertThat(options.get(1).unitPrice()).isNull();
    }

    @Test
    void parsesMeituanTransposedTableWhenTrainNumbersAreNotInFirstRow() {
        String markdown = """
                |  | 一、上午出发直达 | 二、下午出发直达 |
                |:---:|:---:|:---:|
                | 车次 | G3463 | G3481 |
                | 出发时间 | 09:02 | 13:53 |
                | 到达时间 | 16:07 | 20:38 |
                | 票价 | 643.0元 | 681.0元 |
                """;

        var options = parser.parse(markdown, "去程", "武汉", "成都", "二等座", 1);

        assertThat(options).hasSize(2);
        assertThat(options).extracting(TransportOption::trainNumber)
                .containsExactly("G3463", "G3481");

        TransportOption first = options.getFirst();
        assertThat(first.departureTime()).isEqualTo("09:02");
        assertThat(first.arrivalTime()).isEqualTo("16:07");
        assertThat(first.displayedPrice()).isEqualTo("643.0元");
        assertThat(first.unitPrice()).isEqualByComparingTo("643.0");

        TransportOption second = options.get(1);
        assertThat(second.departureTime()).isEqualTo("13:53");
        assertThat(second.arrivalTime()).isEqualTo("20:38");
        assertThat(second.displayedPrice()).isEqualTo("681.0元");
        assertThat(second.unitPrice()).isEqualByComparingTo("681.0");
    }
}

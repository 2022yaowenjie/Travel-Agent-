package com.example.travelagent.integration.railway;

import com.example.travelagent.integration.meituan.MeituanTravelCliClient;
import com.example.travelagent.integration.meituan.MeituanTravelQueryResult;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MeituanTravelTransportProviderTest {

    @Test
    void queriesEachLegSeparatelyAndRetriesLegWithoutTrainNumber() {
        MeituanTravelCliClient client = mock(MeituanTravelCliClient.class);
        when(client.query(anyString(), anyString(), anyString()))
                .thenReturn(success("只返回了早班方案，耗时59分钟"))
                .thenReturn(success("G7315 上海虹桥站 08:00 到 杭州东站 08:59，二等座有票，￥73"))
                .thenReturn(success("G7350 杭州东站 18:00 到 上海虹桥站 18:58，二等座候补，￥4XX"));
        TransportQueryRecorder recorder = new TransportQueryRecorder();
        MeituanTravelTransportProvider provider = new MeituanTravelTransportProvider(
                client, new MeituanTransportParser(), recorder);

        RoundTripTransportResult result = provider.searchRoundTrip(
                "上海", "杭州", LocalDate.of(2026, 9, 7), LocalDate.of(2026, 9, 8),
                1, "二等座");

        assertThat(result.outboundOptions()).hasSize(1);
        assertThat(result.returnOptions()).hasSize(1);
        assertThat(result.outboundOptions().getFirst().unitPrice()).isEqualByComparingTo("73");
        assertThat(result.returnOptions().getFirst().displayedPrice()).isEqualTo("￥4XX");
        assertThat(result.returnOptions().getFirst().unitPrice()).isNull();
        assertThat(result.rawContent()).contains("首次查询", "自动重试", "去程", "返程");
        assertThat(recorder.take()).contains(result);

        ArgumentCaptor<String> query = ArgumentCaptor.forClass(String.class);
        verify(client, times(3)).query(anyString(), query.capture(), anyString());
        assertThat(query.getAllValues()).allMatch(value -> !value.contains("机票"));
        assertThat(query.getAllValues().getFirst()).contains("2026-09-07", "从上海到杭州");
        assertThat(query.getAllValues().get(2)).contains("2026-09-08", "从杭州到上海");
    }

    private MeituanTravelQueryResult success(String content) {
        return new MeituanTravelQueryResult(true, "query", content,
                content.matches(".*￥\\d+.*"), "测试结果");
    }
}

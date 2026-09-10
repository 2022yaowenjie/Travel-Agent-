package com.example.travelagent.integration.route;

import com.example.travelagent.integration.amap.AmapClient;
import com.example.travelagent.integration.amap.AmapProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AmapRouteProviderTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void resolvesPoisBeforeRequestingWalkingRoute() throws Exception {
        AmapClient client = mock(AmapClient.class);
        when(client.searchPoi(anyString(), anyString(), anyString(), anyBoolean(),
                anyInt(), anyInt(), anyString()))
                .thenReturn(objectMapper.readTree("""
                        {"status":"1","pois":[{"id":"A","name":"西湖风景区","address":"西湖区",
                        "location":"120.148950,30.242780","citycode":"0571","adcode":"330106"}]}
                        """))
                .thenReturn(objectMapper.readTree("""
                        {"status":"1","pois":[{"id":"B","name":"灵隐寺","address":"西湖区",
                        "location":"120.101406,30.240179","citycode":"0571","adcode":"330106"}]}
                        """));
        when(client.walking(anyString(), anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(objectMapper.readTree("""
                        {"status":"1","route":{"paths":[{"distance":"6500",
                        "cost":{"duration":"1800"},"steps":[{"instruction":"向西步行100米"}]}]}}
                        """));

        var result = new AmapRouteProvider(client,
                new AmapProperties("https://restapi.amap.com", "test-key"))
                .route("杭州", "西湖风景区", "灵隐寺", "walking");

        assertThat(result.available()).isTrue();
        assertThat(result.origin().name()).isEqualTo("西湖风景区");
        assertThat(result.destination().name()).isEqualTo("灵隐寺");
        assertThat(result.distanceMeters()).isEqualTo(6500L);
        assertThat(result.durationSeconds()).isEqualTo(1800L);
        assertThat(result.instructions()).contains("向西步行100米");
    }

    @Test
    void doesNotCallAmapWhenKeyIsMissing() {
        AmapClient client = mock(AmapClient.class);

        var result = new AmapRouteProvider(client,
                new AmapProperties("https://restapi.amap.com", ""))
                .route("杭州", "西湖风景区", "灵隐寺", "transit");

        assertThat(result.available()).isFalse();
        assertThat(result.notice()).contains("Web服务Key");
        verifyNoInteractions(client);
    }
}

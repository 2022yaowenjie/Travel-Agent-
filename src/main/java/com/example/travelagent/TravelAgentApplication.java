package com.example.travelagent;

import com.example.travelagent.integration.amap.AmapProperties;
import com.example.travelagent.integration.meituan.MeituanTravelProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
@EnableConfigurationProperties({AmapProperties.class, MeituanTravelProperties.class})
@MapperScan("com.example.travelagent.mapper")
public class TravelAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(TravelAgentApplication.class, args);
    }
}

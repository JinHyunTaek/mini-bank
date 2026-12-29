package com.ht.mini_bank.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/** 스케줄러(@Scheduled)를 켜고, 현재 시각을 주는 Clock을 등록한다. 테스트에서는 Clock을 바꿔 날짜를 고정한다. */
@Configuration
@EnableScheduling
public class SchedulingConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}

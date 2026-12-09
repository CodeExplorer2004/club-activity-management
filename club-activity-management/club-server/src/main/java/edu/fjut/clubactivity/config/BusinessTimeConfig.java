package edu.fjut.clubactivity.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 全系统统一使用学校所在业务时区，避免 JVM 部署时区改变后页面阶段与业务校验不一致。
 * 注入 Clock 而不是散落调用 LocalDateTime.now()，也便于后续编写固定时间测试。
 */
@Configuration
public class BusinessTimeConfig {

    @Bean
    public Clock businessClock(@Value("${club.time-zone:Asia/Shanghai}") String timeZone) {
        return Clock.system(ZoneId.of(timeZone));
    }
}

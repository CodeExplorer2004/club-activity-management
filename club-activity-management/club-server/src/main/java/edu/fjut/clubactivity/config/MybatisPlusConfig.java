package edu.fjut.clubactivity.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** MyBatis-Plus 的 Mapper 扫描与分页插件配置。 */
@Configuration
@MapperScan({
        "edu.fjut.clubactivity.user.mapper",
        "edu.fjut.clubactivity.club.mapper",
        "edu.fjut.clubactivity.activity.mapper",
        "edu.fjut.clubactivity.dashboard.mapper",
        "edu.fjut.clubactivity.notification.mapper"
})
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}

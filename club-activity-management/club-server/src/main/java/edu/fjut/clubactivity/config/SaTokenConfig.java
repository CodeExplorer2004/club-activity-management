package edu.fjut.clubactivity.config;

import edu.fjut.clubactivity.auth.interceptor.AuthInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 认证相关基础 Bean。
 *
 * <p>这里只使用 Spring Security Crypto 中经过验证的 BCrypt 实现；登录会话和角色鉴权
 * 仍完全由 Sa-Token 负责，并没有启用 Spring Security 过滤链。</p>
 */
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    public SaTokenConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    /** 把认证拦截器挂载到全部 /api 接口上，统一处理登录与账号状态。 */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor).addPathPatterns("/api/**");
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

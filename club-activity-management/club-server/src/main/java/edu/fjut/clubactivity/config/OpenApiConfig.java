package edu.fjut.clubactivity.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/** OpenAPI 文档与 Sa-Token 请求头认证方式配置，供 Swagger UI 调试接口使用。 */
@Configuration
@OpenAPIDefinition(info = @Info(title = "社团活动管理系统接口", version = "1.0",
        description = "统一返回 Result；code=0 表示成功。需要登录的接口使用登录响应中的 tokenValue 作为 satoken 请求头。"))
@SecurityScheme(name = "satoken", type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.HEADER,
        paramName = "satoken", description = "登录接口返回的 tokenValue")
public class OpenApiConfig {
}

package edu.fjut.clubactivity.auth.interceptor;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

/** API Controller 的统一登录与账号状态边界，角色及数据归属由原业务入口负责。 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final Set<String> PUBLIC_POST_ROUTES = Set.of(
            "/api/auth/login", "/api/auth/register");

    private static final Set<String> PUBLIC_READ_ROUTES = Set.of(
            "/api/activities", "/api/activities/{id}",
            "/api/clubs", "/api/clubs/{id}");

    private final UserMapper userMapper;

    public AuthInterceptor(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    /** 拦截 /api/**：放行公开路由后校验登录态，并拒绝账号不存在或已停用的请求。 */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 未匹配 Controller 的请求交回 MVC，保留未知路由的 404 处理。
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        if (isPublicRequest(request)) {
            return true;
        }

        StpUtil.checkLogin();
        User user = userMapper.selectById(StpUtil.getLoginIdAsLong());
        if (user == null) {
            throw BusinessException.unauthorized("登录账号已不存在，请重新登录");
        }
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            StpUtil.logout();
            throw BusinessException.unauthorized("当前账号已被封禁，请联系管理员");
        }
        return true;
    }

    private boolean isPublicRequest(HttpServletRequest request) {
        // 精确匹配 MVC 路由模板与方法，不把未来新增的单段路径自动公开。
        Object matched = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (!(matched instanceof String route)) {
            return false;
        }
        String method = request.getMethod();
        if ("POST".equals(method)) {
            return PUBLIC_POST_ROUTES.contains(route);
        }
        return ("GET".equals(method) || "HEAD".equals(method))
                && PUBLIC_READ_ROUTES.contains(route);
    }
}

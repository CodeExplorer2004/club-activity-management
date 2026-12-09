package edu.fjut.clubactivity;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * 最小的应用启动测试。
 *
 * <p>它捕获的回归是：依赖、数据库脚本或 Spring 配置发生错误，导致应用连最基本的
 * 上下文都无法启动。业务测试只有在这个基础成立后才有意义。</p>
 */
@SpringBootTest
@ActiveProfiles("test")
class ClubApplicationTests {

    @Test
    void contextLoads() {
        // Spring 能注入并执行到这里，就说明最小应用上下文已经建立成功。
    }
}

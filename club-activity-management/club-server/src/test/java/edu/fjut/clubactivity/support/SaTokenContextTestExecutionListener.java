package edu.fjut.clubactivity.support;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.stp.StpInterface;
import org.springframework.test.context.TestContext;
import org.springframework.test.context.support.AbstractTestExecutionListener;

/**
 * SaManager 是进程级单例，而 Spring 测试会缓存多个上下文。
 * 每次测试绑定当前上下文的角色查询，确保它使用当前事务连接，避免读到其他上下文的快照。
 * 仅管理测试夹具，不改变生产鉴权或事务行为。
 */
public class SaTokenContextTestExecutionListener extends AbstractTestExecutionListener {
    @Override
    public void beforeTestMethod(TestContext testContext) {
        SaManager.setStpInterface(testContext.getApplicationContext().getBean(StpInterface.class));
    }
}

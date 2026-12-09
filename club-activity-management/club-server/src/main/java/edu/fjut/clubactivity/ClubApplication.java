package edu.fjut.clubactivity;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 社团活动管理系统后端入口。
 *
 * <p>MVP 采用模块化单体：所有模块在一个进程中运行，顶层按 auth、club、activity 等
 * 业务目录隔离，模块内再按 controller、service、mapper、entity、dto、vo 分层。</p>
 */
@SpringBootApplication
public class ClubApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClubApplication.class, args);
    }
}

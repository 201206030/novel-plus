package com.java2nb.novel.mapper;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 仅供 novel-common 的 MyBatis 切片集成测试使用的最小启动配置。
 * novel-common 是库模块，本身没有 @SpringBootApplication。
 */
@SpringBootApplication(scanBasePackages = "com.java2nb.novel.mapper")
@MapperScan("com.java2nb.novel.mapper")
public class MybatisTestConfig {
}

package com.bw;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * 启动类
 * @author 平台组
 */
@SpringBootApplication(scanBasePackages = { "com.bw", "com.booway" })
public class Application extends SpringBootServletInitializer {

    /**
     * tomcat部署war包仍然需基于springboot启动类引导程序请勿删除此方法.
     */
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}

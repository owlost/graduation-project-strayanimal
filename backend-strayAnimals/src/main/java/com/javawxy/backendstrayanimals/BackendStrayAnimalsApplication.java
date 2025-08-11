package com.javawxy.backendstrayanimals;



import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableScheduling;


@MapperScan("com.javawxy.backendstrayanimals.mapper")
@EnableAspectJAutoProxy(exposeProxy = true)
@EnableScheduling
@SpringBootApplication
public class BackendStrayAnimalsApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackendStrayAnimalsApplication.class, args);
    }

}

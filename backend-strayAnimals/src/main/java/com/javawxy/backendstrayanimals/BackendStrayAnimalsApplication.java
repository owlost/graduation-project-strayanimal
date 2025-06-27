package com.javawxy.backendstrayanimals;



import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@EnableAspectJAutoProxy(exposeProxy = true)
@MapperScan("com.javawxy.backendstrayanimals.mapper")
@SpringBootApplication
public class BackendStrayAnimalsApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackendStrayAnimalsApplication.class, args);
    }

}

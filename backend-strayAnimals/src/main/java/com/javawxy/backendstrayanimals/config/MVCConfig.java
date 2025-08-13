package com.javawxy.backendstrayanimals.config;

import com.javawxy.backendstrayanimals.utils.LoginInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import javax.annotation.Resource;
import java.io.File;
import java.nio.file.Paths;

/**
 * 把 LoginInterceptor 注册到 Spring MVC 的拦截器链中。
 */
@Configuration
public class MVCConfig implements WebMvcConfigurer {
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Value("${upload.path}")
    private String uploadBasePath;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new LoginInterceptor(stringRedisTemplate))
                .excludePathPatterns(
                        // 用户认证相关
                        "/user/sendCode",
                        "/user/login",
                        
                        // 静态资源
                        "/upload/**",
                        
                        // 系统相关
                        "/error",
                        "/favicon.ico",
                        
                        // 开放给游客的接口
                        "/activity_type/**",            // 活动类型查看
                        "/rescue/**",                   // 救助信息查看（如果有的话）
                        "/ai/**",                       // AI分析接口
                        
                        // 其他可以考虑开放的接口
                        "/image/**"                     // 图片资源
                )
                .addPathPatterns("/**")
                .order(1);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")  // 允许所有来源
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")  // 允许的HTTP方法
                .allowedHeaders("*")  // 允许所有请求头
                .allowCredentials(true)  // 允许发送cookie
                .maxAge(3600);  // 预检请求的有效期，单位为秒
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        System.out.println("配置静态资源映射:");
        System.out.println("请求路径: /upload/**");
        System.out.println("文件路径: file:" + uploadBasePath);
        
        registry.addResourceHandler("/upload/**")
                .addResourceLocations("file:" + uploadBasePath);
    }
}

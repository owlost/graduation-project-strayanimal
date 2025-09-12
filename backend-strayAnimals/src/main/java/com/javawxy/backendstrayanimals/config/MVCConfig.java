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
 * Register LoginInterceptor into Spring MVC interceptor chain.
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
                        // User authentication related
                        "/user/sendCode",
                        "/user/login",
                        
                        // Static resources
                        "/upload/**",
                        
                        // System related
                        "/error",
                        "/favicon.ico",
                        
                        // APIs open to visitors
                        "/activity_type/**",            // Activity type viewing
                        "/ai/**",                       // AI analysis interface
                        
                        "/image/**"                     // Image resources
                )
                .addPathPatterns("/**")
                .order(1);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")  // Allow all origins
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")  // Allowed HTTP methods
                .allowedHeaders("*")  // Allow all request headers
                .allowCredentials(true)  // Allow sending cookies
                .maxAge(3600);  // Preflight request validity period in seconds
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        System.out.println("Configuring static resource mapping:");
        System.out.println("Request path: /upload/**");
        System.out.println("File path: file:" + uploadBasePath);
        
        registry.addResourceHandler("/upload/**")
                .addResourceLocations("file:" + uploadBasePath);
    }
}

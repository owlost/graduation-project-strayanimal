package com.javawxy.backendstrayanimals.utils;

import cn.hutool.core.bean.BeanUtil;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class LoginInterceptor implements HandlerInterceptor {
    private StringRedisTemplate redisTemplate;

    public LoginInterceptor(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String requestURI = request.getRequestURI();
        String method = request.getMethod();
        System.out.println("--- LoginInterceptor Start --- Request URI: " + requestURI + ", Method: " + method);
        
        // group_activity GET request allow visitor，其他方法需要认证
        if (requestURI.startsWith("/group_activity")) {
            if ("GET".equals(method)) {
                System.out.println("visitor can access groupAvtivityList ：" + requestURI);
                return true;
            } else {
                System.out.println(method + " need auth" + requestURI);
            }
        }
        
        // check if it is a picture request
        if (requestURI.startsWith("/upload/")) {
            System.out.println("Image request here: " + requestURI);
        }
        
        //1.get token from frontend
        String token = request.getHeader("Authorization");
        if(token == null || token.isEmpty()){
            //didn't login so interceptor
            System.out.println("未找到 Authorization header，返回401。URI: " + requestURI);
            response.setStatus(401);
            return false;
        }
        String key = Constants.LOGIN_USER_KEY + token;
        //2.get the user according to token(get all entries)
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(key);
        System.out.println(entries);
        //if exists, convert to UserDTO object
        UserDTO userDTO = BeanUtil.fillBeanWithMap(entries, new UserDTO(), false);
        System.out.println(userDTO);
        //save info to threadlocal
        ThreadLocalUtil.saveUser(userDTO);
        //7. refresh token expired time
        redisTemplate.expire(key, Constants.LOGIN_USER_TTL, TimeUnit.MINUTES);
        System.out.println("拦截到请求：" + request.getRequestURI());
        return HandlerInterceptor.super.preHandle(request, response, handler);
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        HandlerInterceptor.super.afterCompletion(request, response, handler, ex);
    }
}

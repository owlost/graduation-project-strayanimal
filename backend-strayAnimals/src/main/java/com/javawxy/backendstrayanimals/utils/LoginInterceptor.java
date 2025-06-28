package com.javawxy.backendstrayanimals.utils;

import cn.hutool.core.bean.BeanUtil;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.Map;

public class LoginInterceptor implements HandlerInterceptor {
    private StringRedisTemplate redisTemplate;

    public LoginInterceptor(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        //1.get token (in head)  -- keep same with frontend
        String token = request.getHeader("authorization");
        if(token == null || token.isEmpty()){
            //didn't login so interceptor
            response.setStatus(401);
            return false;
        }
        //2.get the user according to token
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(Constants.LOGIN_USER_KEY + token);
        if(entries == null || entries.isEmpty()){
            response.setStatus(401);
            return false;
        }
        //        5. 存在的话就转换成UserDTO对象
        UserDTO userDTO = BeanUtil.fillBeanWithMap(entries, new UserDTO(), false);
        //TODO 保存信息到threadlocal

        return HandlerInterceptor.super.preHandle(request, response, handler);
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        HandlerInterceptor.super.afterCompletion(request, response, handler, ex);
    }
}

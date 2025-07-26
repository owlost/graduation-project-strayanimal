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
        System.out.println("--- LoginInterceptor Start --- Request URI: " + request.getRequestURI()); // 在入口处添加日志
        //1.get token (in head)  -- keep same with frontend
        String token = request.getHeader("Authorization");
        if(token == null || token.isEmpty()){
            //didn't login so interceptor
            response.setStatus(401);
            return false;
        }
        String key = Constants.LOGIN_USER_KEY + token;
        //2.get the user according to token(get all entries)
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(key);
        System.out.println(entries);
        
        // ---- 【调试日志】 ----
        if (entries == null || entries.isEmpty()) {
            System.out.println("【调试日志】: 拦截器发现Redis中不存在或已过期, key: " + key + "。将返回401。");
            response.setStatus(401);
            return false;
        } else {
            System.out.println("【调试日志】: 拦截器在Redis中找到key: " + key + "。将刷新有效期并放行。");
        }
        // ---- 【调试日志结束】 ----

        //        5. 存在的话就转换成UserDTO对象
        UserDTO userDTO = BeanUtil.fillBeanWithMap(entries, new UserDTO(), false);
        System.out.println(userDTO);
        //6. 保存信息到threadlocal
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

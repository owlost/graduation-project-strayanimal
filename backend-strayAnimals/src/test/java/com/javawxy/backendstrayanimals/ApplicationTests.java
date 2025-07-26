package com.javawxy.backendstrayanimals;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import javax.annotation.Resource;

@SpringBootTest
public class ApplicationTests {
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Test
    void testSaveActivityData2Redis(){

    }
}

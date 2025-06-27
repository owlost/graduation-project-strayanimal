package com.javawxy.backendstrayanimals.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.mapper.UserMapper;
import com.javawxy.backendstrayanimals.pojo.User;
import com.javawxy.backendstrayanimals.service.IUserService;
import com.javawxy.backendstrayanimals.utils.RegexEditor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Random;
import java.util.concurrent.TimeUnit;

import static com.javawxy.backendstrayanimals.utils.Constants.LOGIN_CODE_PREFIX;
import static com.javawxy.backendstrayanimals.utils.Constants.LOGIN_CODE_TIME;

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private UserMapper userMapper;

    @Override
    public Result sendCode(String phone) {
        if (phone == null || !phone.matches(RegexEditor.PHONE_REGEX)) {
            return Result.fail("Invalid UK phone number format. ");
        }
        Random random = new Random();
        int codeRandom = 100000 + random.nextInt(900000);
        String code = String.valueOf(codeRandom);

        //mock sending code
        log.debug("the code is: " + code);
// sava in redis and set an expired miniute.
        stringRedisTemplate.opsForValue().set(LOGIN_CODE_PREFIX + phone, code, LOGIN_CODE_TIME, TimeUnit.MINUTES);
        return Result.ok(code);
    }
}

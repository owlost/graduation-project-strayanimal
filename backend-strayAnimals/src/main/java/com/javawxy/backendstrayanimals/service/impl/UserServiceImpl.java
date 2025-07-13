package com.javawxy.backendstrayanimals.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.javawxy.backendstrayanimals.dto.LoginDTO;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import com.javawxy.backendstrayanimals.mapper.UserMapper;
import com.javawxy.backendstrayanimals.pojo.User;
import com.javawxy.backendstrayanimals.service.IUserService;
import com.javawxy.backendstrayanimals.utils.RegexEditor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import static com.javawxy.backendstrayanimals.utils.Constants.*;

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private UserMapper userMapper;

    /**
     * send code
     * @param phone
     * @return
     */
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

    /**
     * login
     * @param loginDTO
     * @return
     */
    @Override
    public Result login(LoginDTO loginDTO) {
        //      获取手机号
        String phone = loginDTO.getPhoneNumber();
        //校验手机号
        if (!phone.matches(RegexEditor.PHONE_REGEX)) {
            return Result.fail("Invalid UK phone number format. ");
        }
        //判断验证码是否正确
        String redisCode = stringRedisTemplate.opsForValue().get(LOGIN_CODE_PREFIX + phone);
        if (loginDTO.getCode() == null ||redisCode == null || redisCode.isEmpty() || !redisCode.equals(loginDTO.getCode())) {
            return Result.fail("false code");
        }
        //查询手机号在数据库中是否存在
        User user = query().eq("phone_number", phone).one();
        if (user == null) {
//      如果user不存在就创建新用户,并且赋给user
            user = creatWithPhone(phone);
        }
//        把User转换成UserDTO
        UserDTO userDTO = BeanUtil.copyProperties(user, UserDTO.class);
        //保存用户到session(此时user中无论如何都有值)
        //session.setAttribute("user", userDTO);
//        保存用户信息到Redis中
//        1. 生成堆积token,作为登录令牌
//        String s = UUID.randomUUID().toString();
        String token = UUID.randomUUID().toString(true);
//        2. 将User对象转存为Hash 要把所有的值都放入Hash的话就一定要转为map!
//        这里用BeanUtil.beanToMap
        Map<String, Object> stringObjectMap = BeanUtil.beanToMap(userDTO, new HashMap<>(),
                CopyOptions.create()
                        .setIgnoreNullValue(true)
                        .setIgnoreError(true)
                        .setFieldValueEditor((fieldName, fieldValue) -> {
                            return fieldValue == null ? "" : fieldValue.toString();
                        }));
//        3. 储存
        String tokenKey = LOGIN_USER_KEY + token;
        stringRedisTemplate.opsForHash().putAll(tokenKey, stringObjectMap);
//        设置token有效期
        stringRedisTemplate.expire(tokenKey, LOGIN_USER_TTL, TimeUnit.MINUTES);
//        这里一定要返回token!!!!!!!!!!!!!!!!!!! --> gave fronted end to save in browser
        return Result.ok(token);
    }


    private User creatWithPhone(String phoneNumber) {
        User user = new User();
        user.setPhoneNumber(phoneNumber);
        user.setUsername("user" + RandomUtil.randomString(6));
        save(user);
        return user;
    }


}

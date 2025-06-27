package com.javawxy.backendstrayanimals.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.pojo.User;
import jakarta.servlet.http.HttpSession;

public interface IUserService extends IService<User> {
    public Result sendCode(String phone);

}

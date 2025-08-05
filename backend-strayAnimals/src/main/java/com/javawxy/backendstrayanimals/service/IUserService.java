package com.javawxy.backendstrayanimals.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.javawxy.backendstrayanimals.dto.LoginDTO;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.pojo.User;

public interface IUserService extends IService<User> {
    public Result sendCode(String phone);

    Result login(LoginDTO loginDTO);

    Result becomeVolunteer(String token);

    Result getUserLocation(Integer userId);

    Result updateLocation(Integer userId, Double latitude, Double longitude);

    Result getUserStats(Integer userId);
}

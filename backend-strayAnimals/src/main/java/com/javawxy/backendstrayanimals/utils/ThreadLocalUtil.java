package com.javawxy.backendstrayanimals.utils;

import com.javawxy.backendstrayanimals.dto.UserDTO;

public class ThreadLocalUtil {
    private static final  ThreadLocal<UserDTO> threadL = new ThreadLocal<>();
    public static void saveUser( UserDTO userDTO){
        threadL.set(userDTO);
    }
    //不同用户的请求一定使用不同的线程, 所以就是一个用户, 不用指定任何东西
    public static final void deleteUser(){
        threadL.remove();
    }
    public static  UserDTO getUser(){
        return threadL.get();
    }
}

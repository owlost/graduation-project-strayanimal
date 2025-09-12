package com.javawxy.backendstrayanimals.utils;

import com.javawxy.backendstrayanimals.dto.UserDTO;

public class ThreadLocalUtil {
    private static final  ThreadLocal<UserDTO> threadL = new ThreadLocal<>();
    public static void saveUser( UserDTO userDTO){
        threadL.set(userDTO);
    }
    //different user requests must use different threads, so it is just one user, no need to specify anything
    public static final void deleteUser(){
        threadL.remove();
    }
    public static  UserDTO getUser(){
        return threadL.get();
    }
}

package com.javawxy.backendstrayanimals.dto;

import lombok.Data;

@Data
public class LoginDTO {
    private String phoneNumber;
    private String email;
    private String code;
    private String password;
}

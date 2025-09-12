package com.javawxy.backendstrayanimals.dto;

import lombok.Data;

/**
 * This class exists because
 * If we directly return user to the frontend, it would expose too much privacy and cause excessive storage pressure.
 * So after successful login/user creation, information should be converted to userDTO before storing in session
 */
@Data
public class UserDTO {
    private Integer id;
    private String username;
    private String avatarUrl;
    private String role;
    private Double lastKnownLongitude;
    private  Double lastKnownLatitude;
}

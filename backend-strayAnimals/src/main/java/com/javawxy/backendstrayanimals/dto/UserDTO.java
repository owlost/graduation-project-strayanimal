package com.javawxy.backendstrayanimals.dto;

import lombok.Data;

/**
 * 此类的出现是因为
 * 如果直接用user返回给前端,暴露的隐私太多,而且存储压力过大.
 * 所以在登录/新建用户成功之后,信息向session存储之前要转换成userDTO再存储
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

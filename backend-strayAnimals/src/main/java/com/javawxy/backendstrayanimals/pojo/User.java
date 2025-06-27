package com.javawxy.backendstrayanimals.pojo;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * User Entity
 * Maps to the 'user' table in the database.
 */
@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private String username;

    private String passwordHash;

    private String email;

    private String phoneNumber;

    private String loginMethod;

    private String avatarUrl;

    private String role;

    private String status;

    private LocalDateTime registrationDate;

    private LocalDateTime lastLoginTime;

    private BigDecimal lastKnownLatitude;

    private BigDecimal lastKnownLongitude;
}

package com.javawxy.backendstrayanimals.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * Solo Rescue Update Entity
 * Records progress updates for solo rescue posts.
 */
@Data
@TableName("solo_rescue_update")
public class SoloRescueUpdate {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer rescueId;

    private Integer updaterId;

    private LocalDateTime updateTime;

    private String description;
}
package com.javawxy.backendstrayanimals.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Volunteer Log Entity
 * A ledger of all awarded volunteer hours and credits for each user.
 * 志愿者日志实体类
 * 记录每个用户所有已授予的志愿时长和学分的账本。
 */
@Data
@TableName("volunteer_log")
public class VolunteerLog {

    @TableId(type = IdType.AUTO)
    private Integer id;

    /**
     * ID of the volunteer who earned the credit.
     * 获得该学分的志愿者的ID。
     */
    private Integer userId;

    /**
     * The date the credit was earned.
     * 获得学分的日期。
     */
    private LocalDate logDate;

    /**
     * The number of volunteer hours awarded for the activity.
     * 该活动授予的志愿时长。
     */
    private BigDecimal awardedHours;

    /**
     * A short, human-readable description of the activity performed.
     * 对所参与活动的一个简短、易于阅读的描述。
     */
    private String activityDescription;

    /**
     * The type of activity that generated this log (e.g., 'GROUP_ACTIVITY', 'SOLO_RESCUE').
     * 产生此条日志的活动类型（例如 'GROUP_ACTIVITY', 'SOLO_RESCUE'）。
     */
    private String sourceType;

    /**
     * The ID of the group_activity or solo_rescue.
     * 对应的 group_activity 或 solo_rescue 的ID。
     */
    private Integer sourceId;

    /**
     * Timestamp when this log entry was created.
     * 此日志条目的创建时间戳。
     */
    private LocalDateTime createTime;
}

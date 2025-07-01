package com.javawxy.backendstrayanimals.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Comment Entity
 * Stores all user comments on rescue posts and activities.
 * 评论实体类
 * 存储所有用户对救助帖和活动的评论。
 */
@Data
@TableName("comment")
public class Comment {

    @TableId(type = IdType.AUTO)
    private Integer id;

    /**
     * ID of the user who posted the comment.
     * 发表评论的用户的ID。
     */
    private Integer userId;

    /**
     * The type of post this comment belongs to (e.g., 'SOLO_RESCUE', 'GROUP_ACTIVITY').
     * 此评论所属的帖子类型（例如 'SOLO_RESCUE', 'GROUP_ACTIVITY'）。
     */
    private String parentType;

    /**
     * The ID of the solo_rescue or group_activity.
     * 对应的 solo_rescue 或 group_activity 的ID。
     */
    private Integer parentId;

    /**
     * The text content of the comment.
     * 评论的文本内容。
     */
    private String content;

    /**
     * Timestamp when the comment was posted.
     * 评论发表时的时间戳。
     */
    private LocalDateTime createTime;
}

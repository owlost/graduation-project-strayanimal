package com.javawxy.backendstrayanimals.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("comment")
public class Comment {

    @TableId(type = IdType.AUTO)
    private Integer id;
    
    private Integer userId;

    private String parentType;

    private Integer parentId;

    private String content;

    private LocalDateTime createTime;
}

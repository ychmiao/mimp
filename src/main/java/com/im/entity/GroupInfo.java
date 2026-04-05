package com.im.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("group_info")
public class GroupInfo {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    // 群主ID
    private Long ownerId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
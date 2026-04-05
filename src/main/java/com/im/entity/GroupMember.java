package com.im.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("group_member")
public class GroupMember {

    private Long groupId;

    private Long userId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime joinTime;
}
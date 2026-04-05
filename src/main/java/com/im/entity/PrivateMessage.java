package com.im.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("private_message")
public class PrivateMessage {

    @TableId(type = IdType.AUTO)
    private Long id;

    // 消息唯一ID，用于幂等
    private String msgId;

    // 发送者ID
    private Long fromId;

    // 接收者ID
    private Long toId;

    private String content;

    // 0未读 1已读
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
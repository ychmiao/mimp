package com.im.service;

import com.im.entity.PrivateMessage;
import java.util.List;

public interface GroupMessageService {

    // 发送群聊消息
    void sendGroupMessage(Long fromId, Long groupId, String content);

    // 查询历史消息（先走Redis缓存）
    List<PrivateMessage> getHistoryMessages(Long userId, Long toId);
}
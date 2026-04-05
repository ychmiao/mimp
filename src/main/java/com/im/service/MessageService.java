package com.im.service;

import com.im.entity.PrivateMessage;
import java.util.List;

public interface MessageService {

    // 发送单聊消息
    void sendPrivateMessage(Long fromId, Long toId, String content);

    // 拉取离线消息
    List<PrivateMessage> getOfflineMessages(Long userId);
}
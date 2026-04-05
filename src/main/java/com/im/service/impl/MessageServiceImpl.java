package com.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.im.config.RabbitMQConfig;
import com.im.entity.PrivateMessage;
import com.im.mapper.PrivateMessageMapper;
import com.im.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final PrivateMessageMapper privateMessageMapper;
    private final RabbitTemplate rabbitTemplate;
    private final StringRedisTemplate redisTemplate;

    @Override
    public void sendPrivateMessage(Long fromId, Long toId, String content) {
        // 生成唯一消息ID
        String msgId = UUID.randomUUID().toString().replace("-", "");

        // 消息存入MySQL
        PrivateMessage message = new PrivateMessage();
        message.setMsgId(msgId);
        message.setFromId(fromId);
        message.setToId(toId);
        message.setContent(content);
        message.setStatus(0);
        privateMessageMapper.insert(message);

        // 发送到RabbitMQ异步推送
        String payload = msgId + "|" + fromId + "|" + toId + "|" + content;
        rabbitTemplate.convertAndSend(
            RabbitMQConfig.DIRECT_EXCHANGE,
            RabbitMQConfig.PRIVATE_ROUTING_KEY,
            payload
        );
    }

    @Override
    public List<PrivateMessage> getOfflineMessages(Long userId) {
        // 查询所有未读消息
        List<PrivateMessage> messages = privateMessageMapper.selectList(
            new LambdaQueryWrapper<PrivateMessage>()
                .eq(PrivateMessage::getToId, userId)
                .eq(PrivateMessage::getStatus, 0)
        );

        if (!messages.isEmpty()) {
            // 批量标记已读
            privateMessageMapper.update(null,
                new LambdaUpdateWrapper<PrivateMessage>()
                    .eq(PrivateMessage::getToId, userId)
                    .eq(PrivateMessage::getStatus, 0)
                    .set(PrivateMessage::getStatus, 1)
            );

            // 清除Redis未读计数
            messages.stream()
                .map(PrivateMessage::getFromId)
                .distinct()
                .forEach(fromId -> redisTemplate.delete(
                    "unread:" + userId + ":" + fromId
                ));
        }
        return messages;
    }
}
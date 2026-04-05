package com.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.im.config.RabbitMQConfig;
import com.im.entity.GroupMessage;
import com.im.entity.PrivateMessage;
import com.im.mapper.GroupMessageMapper;
import com.im.mapper.PrivateMessageMapper;
import com.im.service.GroupMessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GroupMessageServiceImpl implements GroupMessageService {

    private final GroupMessageMapper groupMessageMapper;
    private final PrivateMessageMapper privateMessageMapper;
    private final RabbitTemplate rabbitTemplate;
    private final StringRedisTemplate redisTemplate;

    @Override
    public void sendGroupMessage(Long fromId, Long groupId, String content) {
        // 生成唯一消息ID
        String msgId = UUID.randomUUID().toString().replace("-", "");

        // 存入MySQL
        GroupMessage message = new GroupMessage();
        message.setMsgId(msgId);
        message.setGroupId(groupId);
        message.setFromId(fromId);
        message.setContent(content);
        groupMessageMapper.insert(message);

        // 发到RabbitMQ Fanout Exchange广播
        String payload = msgId + "|" + fromId + "|" + groupId + "|" + content;
        rabbitTemplate.convertAndSend(RabbitMQConfig.FANOUT_EXCHANGE, "", payload);
    }

    @Override
    public List<PrivateMessage> getHistoryMessages(Long userId, Long toId) {
        String cacheKey = "history:" + userId + ":" + toId;

        // 先查Redis缓存
        List<String> cached = redisTemplate.opsForList().range(cacheKey, 0, -1);
        if (cached != null && !cached.isEmpty()) {
            return cached.stream().map(s -> {
                PrivateMessage msg = new PrivateMessage();
                msg.setContent(s);
                return msg;
            }).collect(Collectors.toList());
        }

        // Redis没有，查MySQL最近50条
        List<PrivateMessage> messages = privateMessageMapper.selectList(
            new LambdaQueryWrapper<PrivateMessage>()
                .and(w -> w.eq(PrivateMessage::getFromId, userId)
                           .eq(PrivateMessage::getToId, toId))
                .or(w -> w.eq(PrivateMessage::getFromId, toId)
                          .eq(PrivateMessage::getToId, userId))
                .orderByDesc(PrivateMessage::getCreateTime)
                .last("LIMIT 50")
        );

        // 写入Redis缓存，过期1小时
        if (!messages.isEmpty()) {
            List<String> contents = messages.stream()
                .map(PrivateMessage::getContent)
                .collect(Collectors.toList());
            redisTemplate.opsForList().rightPushAll(cacheKey, contents);
            // 最多保留50条
            redisTemplate.opsForList().trim(cacheKey, 0, 49);
            redisTemplate.expire(cacheKey, 1, TimeUnit.HOURS);
        }

        return messages;
    }
}
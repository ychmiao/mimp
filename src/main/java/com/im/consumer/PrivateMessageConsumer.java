package com.im.consumer;

import com.im.config.RabbitMQConfig;
import com.im.websocket.WebSocketManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

@Slf4j
@Component
@RequiredArgsConstructor
public class PrivateMessageConsumer {

    private final WebSocketManager webSocketManager;
    private final StringRedisTemplate redisTemplate;

    @RabbitListener(queues = RabbitMQConfig.PRIVATE_QUEUE)
    public void handlePrivateMessage(String payload) {
        try {
            // 幂等校验：防止重复消费
            String[] parts = payload.split("\\|");
            String msgId = parts[0];
            Long fromId = Long.valueOf(parts[1]);
            Long toId = Long.valueOf(parts[2]);
            String content = parts[3];

            String idempotentKey = "msg:consumed:" + msgId;
            Boolean isNew = redisTemplate.opsForValue().setIfAbsent(idempotentKey, "1");
            if (Boolean.FALSE.equals(isNew)) {
                log.warn("消息 {} 已消费，跳过", msgId);
                return;
            }

            // 判断接收方是否在线
            if (webSocketManager.isOnline(toId)) {
                // 在线：直接推送WebSocket
                WebSocketSession session = webSocketManager.getSession(toId);
                String message = String.format(
                    "{\"type\":\"private\",\"fromId\":%d,\"content\":\"%s\"}",
                    fromId, content
                );
                session.sendMessage(new TextMessage(message));
                log.info("消息推送成功 -> 用户{}", toId);
            } else {
                // 离线：累加未读数
                redisTemplate.opsForValue().increment("unread:" + toId + ":" + fromId);
                log.info("用户{}离线，未读数+1", toId);
            }
        } catch (Exception e) {
            log.error("消息处理失败：{}", e.getMessage());
        }
    }
}
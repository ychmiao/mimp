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

import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class GroupMessageConsumer {

    private final WebSocketManager webSocketManager;
    private final StringRedisTemplate redisTemplate;

    @RabbitListener(queues = RabbitMQConfig.GROUP_QUEUE)
    public void handleGroupMessage(String payload) {
        try {
            // 幂等校验
            String[] parts = payload.split("\\|");
            String msgId = parts[0];
            Long fromId = Long.valueOf(parts[1]);
            Long groupId = Long.valueOf(parts[2]);
            String content = parts[3];

            String idempotentKey = "msg:consumed:" + msgId;
            Boolean isNew = redisTemplate.opsForValue().setIfAbsent(idempotentKey, "1");
            if (Boolean.FALSE.equals(isNew)) {
                log.warn("群消息 {} 已消费，跳过", msgId);
                return;
            }

            // 从Redis获取群成员列表
            Set<String> members = redisTemplate.opsForSet()
                .members("group:members:" + groupId);

            if (members == null || members.isEmpty()) {
                log.warn("群 {} 没有成员", groupId);
                return;
            }

            // 遍历群成员，在线的推送WebSocket
            String message = String.format(
                "{\"type\":\"group\",\"fromId\":%d,\"groupId\":%d,\"content\":\"%s\"}",
                fromId, groupId, content
            );

            for (String memberIdStr : members) {
                Long memberId = Long.valueOf(memberIdStr);
                // 不给发送者自己推送
                if (memberId.equals(fromId)) continue;

                if (webSocketManager.isOnline(memberId)) {
                    WebSocketSession session = webSocketManager.getSession(memberId);
                    session.sendMessage(new TextMessage(message));
                    log.info("群消息推送成功 -> 用户{}", memberId);
                }
            }
        } catch (Exception e) {
            log.error("群消息处理失败：{}", e.getMessage());
        }
    }
}
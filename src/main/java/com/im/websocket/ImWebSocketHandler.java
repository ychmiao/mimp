package com.im.websocket;

import com.im.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Slf4j
@Component
@RequiredArgsConstructor
public class ImWebSocketHandler extends TextWebSocketHandler {

    private final WebSocketManager webSocketManager;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;

    /**
     * 用户建立连接
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        // 从URL参数获取token：ws://localhost:8080/ws?token=xxx
        String query = session.getUri().getQuery();
        String token = query.replace("token=", "");

        Long userId = jwtUtil.parseToken(token);
        if (userId == null) {
            log.warn("无效token，关闭连接");
            try { session.close(); } catch (Exception ignored) {}
            return;
        }

        // 存入WebSocketManager
        webSocketManager.addSession(userId, session);
        // Redis记录在线状态
        redisTemplate.opsForHash().put("online:users", String.valueOf(userId), "1");
        log.info("用户 {} 连接成功", userId);
    }

    /**
     * 用户断开连接
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String query = session.getUri().getQuery();
        String token = query.replace("token=", "");
        Long userId = jwtUtil.parseToken(token);
        if (userId != null) {
            webSocketManager.removeSession(userId);
            // Redis移除在线状态
            redisTemplate.opsForHash().delete("online:users", String.valueOf(userId));
            log.info("用户 {} 断开连接", userId);
        }
    }

    /**
     * 收到客户端消息
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        log.info("收到消息：{}", message.getPayload());
    }
}
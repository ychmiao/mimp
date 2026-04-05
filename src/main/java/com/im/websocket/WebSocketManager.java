package com.im.websocket;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class WebSocketManager {

    // 维护在线用户：userId -> WebSocketSession
    private static final ConcurrentHashMap<Long, WebSocketSession> SESSION_MAP
            = new ConcurrentHashMap<>();

    /**
     * 用户上线，添加Session
     */
    public void addSession(Long userId, WebSocketSession session) {
        SESSION_MAP.put(userId, session);
        log.info("用户 {} 上线，当前在线人数：{}", userId, SESSION_MAP.size());
    }

    /**
     * 用户下线，移除Session
     */
    public void removeSession(Long userId) {
        SESSION_MAP.remove(userId);
        log.info("用户 {} 下线，当前在线人数：{}", userId, SESSION_MAP.size());
    }

    /**
     * 获取用户Session
     */
    public WebSocketSession getSession(Long userId) {
        return SESSION_MAP.get(userId);
    }

    /**
     * 判断用户是否在线
     */
    public boolean isOnline(Long userId) {
        return SESSION_MAP.containsKey(userId) &&
               SESSION_MAP.get(userId).isOpen();
    }
}
package com.im.controller;

import com.im.entity.PrivateMessage;
import com.im.service.MessageService;
import com.im.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/message")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;
    private final JwtUtil jwtUtil;

    /**
     * 发送单聊消息
     */
    @PostMapping("/send")
    public Map<String, Object> send(
            @RequestHeader("Authorization") String token,
            @RequestBody Map<String, Object> params) {
        Long fromId = jwtUtil.parseToken(token.replace("Bearer ", ""));
        Long toId = Long.valueOf(params.get("toId").toString());
        String content = params.get("content").toString();
        messageService.sendPrivateMessage(fromId, toId, content);
        return Map.of("msg", "发送成功");
    }

    /**
     * 拉取离线消息
     */
    @GetMapping("/offline")
    public List<PrivateMessage> offline(
            @RequestHeader("Authorization") String token) {
        Long userId = jwtUtil.parseToken(token.replace("Bearer ", ""));
        return messageService.getOfflineMessages(userId);
    }
}
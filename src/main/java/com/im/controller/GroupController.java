package com.im.controller;

import com.im.service.GroupMessageService;
import com.im.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/group")
@RequiredArgsConstructor
public class GroupController {

    private final GroupMessageService groupMessageService;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;

    /**
     * 发送群聊消息
     */
    @PostMapping("/send")
    public Map<String, Object> send(
            @RequestHeader("Authorization") String token,
            @RequestBody Map<String, Object> params) {
        Long fromId = jwtUtil.parseToken(token.replace("Bearer ", ""));
        Long groupId = Long.valueOf(params.get("groupId").toString());
        String content = params.get("content").toString();
        groupMessageService.sendGroupMessage(fromId, groupId, content);
        return Map.of("msg", "发送成功");
    }

    /**
     * 加入群组（同时把用户加入Redis群成员列表）
     */
    @PostMapping("/join")
    public Map<String, Object> join(
            @RequestHeader("Authorization") String token,
            @RequestBody Map<String, Object> params) {
        Long userId = jwtUtil.parseToken(token.replace("Bearer ", ""));
        Long groupId = Long.valueOf(params.get("groupId").toString());
        redisTemplate.opsForSet().add("group:members:" + groupId, String.valueOf(userId));
        return Map.of("msg", "加入成功");
    }
}
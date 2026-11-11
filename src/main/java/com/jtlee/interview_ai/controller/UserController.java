package com.jtlee.interview_ai.controller;

import com.jtlee.interview_ai.entity.SysUser;
import com.jtlee.interview_ai.service.SysUserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final SysUserService sysUserService;

    public UserController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(
            @RequestAttribute Long userId
    ) {
        SysUser user = sysUserService.getById(userId);

        if (user == null || user.getStatus() == 0) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                    Map.of(
                            "code", 403,
                            "message", "用户不存在或已被禁用"
                    )
            );
        }

        Map<String, Object> userData = Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "realName", user.getRealName() == null
                        ? "" : user.getRealName(),
                "email", user.getEmail() == null
                        ? "" : user.getEmail(),
                "role", user.getRole(),
                "status", user.getStatus()
        );

        return ResponseEntity.ok(
                Map.of(
                        "code", 200,
                        "message", "查询成功",
                        "data", userData
                )
        );
    }
}
package com.jtlee.interview_ai.controller;

import com.jtlee.interview_ai.dto.RegisterRequest;
import com.jtlee.interview_ai.entity.SysUser;
import com.jtlee.interview_ai.service.SysUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.jtlee.interview_ai.dto.LoginRequest;
import com.jtlee.interview_ai.util.JwtUtil;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final SysUserService sysUserService;
    private final JwtUtil jwtUtil;

    public AuthController(
            SysUserService sysUserService,
            JwtUtil jwtUtil
    ) {
        this.sysUserService = sysUserService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        String username = request.getUsername().trim();

        if (sysUserService.usernameExists(username)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    Map.of(
                            "code", 409,
                            "message", "用户名已存在"
                    )
            );
        }

        if (sysUserService.emailExists(request.getEmail())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    Map.of(
                            "code", 409,
                            "message", "邮箱已被使用"
                    )
            );
        }

        SysUser user = sysUserService.register(request);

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

        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of(
                        "code", 201,
                        "message", "注册成功",
                        "data", userData
                )
        );
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @Valid @RequestBody LoginRequest request
    ) {
        SysUser user = sysUserService.login(request);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of(
                            "code", 401,
                            "message", "用户名或密码错误"
                    )
            );
        }

        if (user.getStatus() == null || user.getStatus() == 0) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                    Map.of(
                            "code", 403,
                            "message", "账号已被禁用"
                    )
            );
        }

        String token = jwtUtil.generateToken(
                user.getId(),
                user.getUsername(),
                user.getRole()
        );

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
                        "message", "登录成功",
                        "token", token,
                        "data", userData
                )
        );
    }
}
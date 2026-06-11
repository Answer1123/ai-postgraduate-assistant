package com.ai.postgraduate.controller;

import com.ai.postgraduate.common.Result;
import com.ai.postgraduate.entity.User;
import com.ai.postgraduate.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Tag(name = "用户模块")
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Value("${file.upload-dir:uploads/avatars}")
    private String uploadDir;

    @Operation(summary = "微信登录")
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> params) {
        String code = params.get("code");
        User user = userService.login(code, "考研人", null);
        Map<String, Object> data = new HashMap<>();
        data.put("token", "token_" + user.getId());
        data.put("userId", user.getId());
        data.put("nickname", user.getNickname());
        data.put("avatar", user.getAvatar() != null ? user.getAvatar() : "");
        return Result.success(data);
    }

    @Operation(summary = "获取用户信息")
    @GetMapping("/info")
    public Result<User> getInfo(@RequestHeader("token") String token) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        User user = userService.getById(userId);
        return Result.success(user != null ? user : new User());
    }

    @Operation(summary = "更新用户信息")
    @PutMapping("/update")
    public Result<User> update(@RequestHeader("token") String token, @RequestBody Map<String, String> params) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error(500, "用户不存在");
        }
        if (params.containsKey("nickname")) {
            user.setNickname(params.get("nickname"));
        }
        if (params.containsKey("avatar")) {
            user.setAvatar(params.get("avatar"));
        }
        userService.updateById(user);
        return Result.success(user);
    }

    @Operation(summary = "上传头像")
    @PostMapping("/avatar")
    public Result<String> uploadAvatar(@RequestHeader("token") String token, @RequestParam("file") MultipartFile file) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        if (file.isEmpty()) {
            return Result.error("文件为空");
        }
        try {
            // 使用相对于项目的固定路径，确保无论从哪里启动都指向正确位置
            String baseDir = new File(System.getProperty("user.dir")).getAbsolutePath();
            // 如果不在 backend 目录下，尝试找到正确的目录
            if (!baseDir.endsWith("backend")) {
                File backendDir = new File(baseDir, "Code/backend");
                if (backendDir.exists()) {
                    baseDir = backendDir.getAbsolutePath();
                }
            }
            File dir = new File(baseDir, uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String ext = file.getOriginalFilename();
            ext = ext != null && ext.contains(".") ? ext.substring(ext.lastIndexOf(".")) : ".jpg";
            String filename = "avatar_" + userId + "_" + UUID.randomUUID().toString().substring(0, 8) + ext;
            File dest = new File(dir, filename);
            file.transferTo(dest);

            // 更新用户头像路径
            String avatarPath = "/uploads/avatars/" + filename;
            User user = userService.getById(userId);
            if (user != null) {
                user.setAvatar(avatarPath);
                userService.updateById(user);
            }
            return Result.success(avatarPath);
        } catch (IOException e) {
            return Result.error("上传失败：" + e.getMessage());
        }
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.success();
    }

    private Long extractUserId(String token) {
        if (token == null || !token.startsWith("token_")) {
            return null;
        }
        try {
            return Long.parseLong(token.substring(6));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

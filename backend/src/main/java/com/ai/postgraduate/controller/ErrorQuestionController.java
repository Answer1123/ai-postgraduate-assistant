package com.ai.postgraduate.controller;

import com.ai.postgraduate.common.Result;
import com.ai.postgraduate.entity.ErrorQuestion;
import com.ai.postgraduate.service.AiService;
import com.ai.postgraduate.service.ErrorQuestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Tag(name = "错题管理模块")
@RestController
@RequestMapping("/api/error")
public class ErrorQuestionController {

    @Autowired
    private ErrorQuestionService errorQuestionService;

    @Autowired
    private AiService aiService;

    @Operation(summary = "上传错题图片并调用AI提取题干")
    @PostMapping("/extract")
    public Result<Map<String, String>> extract(
            @RequestHeader("token") String token,
            @RequestParam("file") MultipartFile file,
            @RequestParam("subject") String subject,
            @RequestParam("questionType") String questionType) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        if (file.isEmpty()) {
            return Result.error("请选择图片");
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
            File imgDir = new File(baseDir, "uploads/error_images");
            if (!imgDir.exists()) {
                imgDir.mkdirs();
            }
            String ext = file.getOriginalFilename();
            ext = ext != null && ext.contains(".") ? ext.substring(ext.lastIndexOf(".")) : ".jpg";
            String filename = "error_" + userId + "_" + UUID.randomUUID().toString().substring(0, 8) + ext;
            File dest = new File(imgDir, filename);
            // 先读取图片字节（在 transferTo 之前，否则 transferTo 后临时文件会被清理）
            byte[] imageBytes = file.getBytes();
            file.transferTo(dest);
            String imageUrl = "/uploads/error_images/" + filename;

            // 调用 AI 提取题干（现在会返回 content + processInfo）
            Map<String, String> aiResult = aiService.extractQuestionFromImage(imageBytes, subject, questionType);
            String extractedContent = aiResult.get("content");
            String processInfo = aiResult.get("processInfo");

            Map<String, String> data = new java.util.HashMap<>();
            data.put("content", extractedContent);
            data.put("imageUrl", imageUrl);
            data.put("processInfo", processInfo != null ? processInfo : "");
            return Result.success(data);
        } catch (IOException e) {
            return Result.error("上传失败：" + e.getMessage());
        }
    }

    @Operation(summary = "添加错题")
    @PostMapping("/add")
    public Result<Void> add(@RequestHeader("token") String token, @RequestBody Map<String, String> params) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        ErrorQuestion eq = new ErrorQuestion();
        eq.setUserId(userId);
        eq.setContent(params.get("content"));
        eq.setSubject(params.get("subject"));
        eq.setQuestionType(params.get("questionType"));
        eq.setWrongAnswer(params.get("wrongAnswer"));
        eq.setCorrectAnswer(params.get("correctAnswer"));
        eq.setRemark(params.get("remark"));
        eq.setImageUrl(params.get("imageUrl"));
        errorQuestionService.save(eq);
        return Result.success();
    }

    @Operation(summary = "更新错题备注")
    @PostMapping("/updateRemark")
    public Result<Void> updateRemark(@RequestHeader("token") String token, @RequestBody Map<String, Object> params) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        Long id = Long.valueOf(params.get("id").toString());
        ErrorQuestion eq = errorQuestionService.getById(id);
        if (eq != null && eq.getUserId().equals(userId)) {
            eq.setRemark(params.get("remark") != null ? params.get("remark").toString() : null);
            errorQuestionService.updateById(eq);
        }
        return Result.success();
    }

    @Operation(summary = "获取错题列表")
    @GetMapping("/list")
    public Result<List<ErrorQuestion>> list(@RequestHeader("token") String token) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        List<ErrorQuestion> list = errorQuestionService.lambdaQuery()
                .eq(ErrorQuestion::getUserId, userId)
                .orderByDesc(ErrorQuestion::getCreateTime)
                .list();
        return Result.success(list);
    }

    @Operation(summary = "删除错题")
    @PostMapping("/delete")
    public Result<Void> delete(@RequestHeader("token") String token, @RequestBody Map<String, Object> params) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        Long id = Long.valueOf(params.get("id").toString());
        ErrorQuestion eq = errorQuestionService.getById(id);
        if (eq != null && eq.getUserId().equals(userId)) {
            errorQuestionService.removeById(id);
        }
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

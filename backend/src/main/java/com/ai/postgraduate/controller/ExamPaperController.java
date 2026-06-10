package com.ai.postgraduate.controller;

import com.ai.postgraduate.common.Result;
import com.ai.postgraduate.entity.ExamPaper;
import com.ai.postgraduate.service.AiService;
import com.ai.postgraduate.service.ExamPaperService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "试题生成模块")
@RestController
@RequestMapping("/api/ai/paper")
public class ExamPaperController {

    @Autowired
    private ExamPaperService examPaperService;

    @Autowired
    private AiService aiService;

    @SuppressWarnings("unchecked")
    @Operation(summary = "生成个性化考研试题")
    @PostMapping("/generate")
    public Result<Map<String, Object>> generate(@RequestHeader("token") String token,
                                                @RequestBody Map<String, Object> params) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }

        String subject = (String) params.getOrDefault("subject", "数学");
        Map<String, Integer> questionTypes = (Map<String, Integer>) params.getOrDefault("questionTypes", new HashMap<>());
        if (questionTypes.isEmpty()) {
            questionTypes.put("选择题", 3);
            questionTypes.put("填空题", 3);
            questionTypes.put("解答题", 2);
        }

        // 直接使用学科名作为薄弱点，避免上一次诊断的薄弱点跨学科污染
        String weakPoints = subject + "基础知识";

        // 调用 AI 生成试题
        Map<String, Object> paperData = aiService.generatePaper(subject, weakPoints, questionTypes);

        // 保存到数据库
        ExamPaper paper = new ExamPaper();
        paper.setUserId(userId);
        paper.setTitle((String) paperData.getOrDefault("title", subject + "考研试题"));
        paper.setContent((String) paperData.getOrDefault("content", ""));
        examPaperService.save(paper);

        Map<String, Object> data = new HashMap<>();
        data.put("paperId", paper.getId());
        data.put("title", paper.getTitle());
        data.put("content", paper.getContent());
        data.put("questionsRaw", paperData.get("questionsRaw"));
        return Result.success(data);
    }

    @Operation(summary = "获取试题列表")
    @GetMapping("/list")
    public Result<List<ExamPaper>> list(@RequestHeader("token") String token) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        List<ExamPaper> list = examPaperService.lambdaQuery()
                .eq(ExamPaper::getUserId, userId)
                .orderByDesc(ExamPaper::getCreateTime)
                .list();
        return Result.success(list);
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

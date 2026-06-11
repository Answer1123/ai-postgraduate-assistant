package com.ai.postgraduate.controller;

import com.ai.postgraduate.common.Result;
import com.ai.postgraduate.entity.Diagnosis;
import com.ai.postgraduate.entity.ErrorQuestion;
import com.ai.postgraduate.entity.ExamPaper;
import com.ai.postgraduate.service.AiService;
import com.ai.postgraduate.service.DiagnosisService;
import com.ai.postgraduate.service.ErrorQuestionService;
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

    @Autowired
    private DiagnosisService diagnosisService;

    @Autowired
    private ErrorQuestionService errorQuestionService;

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

        // ===== 智能薄弱点提取（关键修改）=====
        String weakPoints = getSmartWeakPoints(userId, subject);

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

    /**
     * 智能获取薄弱点：优先使用诊断记录，其次使用错题，最后使用默认值
     */
    private String getSmartWeakPoints(Long userId, String subject) {
        // 1. 先查询该用户该学科的最新诊断记录
        Diagnosis latestDiagnosis = diagnosisService.lambdaQuery()
                .eq(Diagnosis::getUserId, userId)
                .eq(Diagnosis::getSubject, subject)
                .orderByDesc(Diagnosis::getCreateTime)
                .last("LIMIT 1")
                .one();

        if (latestDiagnosis != null && latestDiagnosis.getWeakPoints() != null
                && !latestDiagnosis.getWeakPoints().isEmpty()) {
            return latestDiagnosis.getWeakPoints();
        }

        // 2. 没有诊断记录，查询该学科的错题并进行临时诊断
        List<ErrorQuestion> errors = errorQuestionService.lambdaQuery()
                .eq(ErrorQuestion::getUserId, userId)
                .eq(ErrorQuestion::getSubject, subject)
                .list();

        if (!errors.isEmpty()) {
            Map<String, Object> tempDiag = aiService.diagnose(errors, null, subject);
            String tempWeakPoints = (String) tempDiag.get("weakPoints");
            if (tempWeakPoints != null && !tempWeakPoints.isEmpty()
                    && !"暂无数据".equals(tempWeakPoints)) {
                return tempWeakPoints;
            }
        }

        // 3. 都没有数据，使用默认值
        return subject + "基础知识";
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
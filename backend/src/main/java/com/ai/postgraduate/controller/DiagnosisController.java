package com.ai.postgraduate.controller;

import com.ai.postgraduate.common.Result;
import com.ai.postgraduate.entity.AnswerRecord;
import com.ai.postgraduate.entity.Diagnosis;
import com.ai.postgraduate.entity.ErrorQuestion;
import com.ai.postgraduate.service.AiService;
import com.ai.postgraduate.service.AnswerRecordService;
import com.ai.postgraduate.service.DiagnosisService;
import com.ai.postgraduate.service.ErrorQuestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "AI诊断模块")
@RestController
@RequestMapping("/api/ai")
public class DiagnosisController {

    @Autowired
    private DiagnosisService diagnosisService;

    @Autowired
    private ErrorQuestionService errorQuestionService;

    @Autowired
    private AnswerRecordService answerRecordService;

    @Autowired
    private AiService aiService;

    @Operation(summary = "生成诊断结果")
    @PostMapping("/diagnose")
    public Result<Map<String, Object>> diagnose(@RequestHeader("token") String token,
                                                @RequestBody Map<String, String> params) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }

        String subject = params.getOrDefault("subject", "数学");

        // 获取该用户指定学科的错题列表
        List<ErrorQuestion> errors = errorQuestionService.lambdaQuery()
                .eq(ErrorQuestion::getUserId, userId)
                .eq(ErrorQuestion::getSubject, subject)
                .orderByDesc(ErrorQuestion::getCreateTime)
                .list();

        // 获取该用户最近的答题记录（前10条）
        List<AnswerRecord> answerRecords = answerRecordService.lambdaQuery()
                .eq(AnswerRecord::getUserId, userId)
                .orderByDesc(AnswerRecord::getCreateTime)
                .last("LIMIT 10")
                .list();

        // 调用 AI 诊断（综合错题和答题记录）
        Map<String, Object> aiResult = aiService.diagnose(errors, answerRecords, subject);
        String weakPointsStr = (String) aiResult.getOrDefault("weakPoints", "");
        String analysis = (String) aiResult.getOrDefault("analysis", "");

        // 转为列表
        String[] weakArr = weakPointsStr.split(",");
        List<String> weakList = new java.util.ArrayList<>();
        for (String w : weakArr) {
            String trimmed = w.trim();
            if (!trimmed.isEmpty()) {
                weakList.add(trimmed);
            }
        }

        // 保存诊断记录
        Diagnosis diagnosis = new Diagnosis();
        diagnosis.setUserId(userId);
        diagnosis.setSubject(subject);
        diagnosis.setWeakPoints(weakPointsStr);
        diagnosis.setAnalysis(analysis);
        diagnosisService.save(diagnosis);

        Map<String, Object> data = new HashMap<>();
        data.put("weakPoints", weakPointsStr);
        data.put("weakList", weakList);
        data.put("analysis", analysis);
        data.put("createTime", diagnosis.getCreateTime());
        data.put("subject", subject);
        return Result.success(data);
    }

    @Operation(summary = "获取历史诊断记录")
    @GetMapping("/diagnosis/history")
    public Result<List<Diagnosis>> history(@RequestHeader("token") String token) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        List<Diagnosis> list = diagnosisService.lambdaQuery()
                .eq(Diagnosis::getUserId, userId)
                .orderByDesc(Diagnosis::getCreateTime)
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
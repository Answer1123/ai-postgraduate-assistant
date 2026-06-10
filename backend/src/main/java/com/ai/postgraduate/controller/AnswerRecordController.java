package com.ai.postgraduate.controller;

import com.ai.postgraduate.common.Result;
import com.ai.postgraduate.entity.AnswerRecord;
import com.ai.postgraduate.entity.ExamPaper;
import com.ai.postgraduate.service.AiService;
import com.ai.postgraduate.service.AnswerRecordService;
import com.ai.postgraduate.service.ExamPaperService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "答题记录模块")
@RestController
@RequestMapping("/api/answer")
public class AnswerRecordController {

    @Autowired
    private AnswerRecordService answerRecordService;

    @Autowired
    private ExamPaperService examPaperService;

    @Autowired
    private AiService aiService;

    @Operation(summary = "保存前端自检答题记录（无需AI批改）")
    @PostMapping("/saveRecord")
    public Result<Map<String, Object>> saveRecord(@RequestHeader("token") String token,
                                                  @RequestBody Map<String, Object> params) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }

        Long paperId = Long.valueOf(params.get("paperId").toString());
        String details = (String) params.getOrDefault("details", "");
        Integer correctCount = (Integer) params.getOrDefault("correctCount", 0);
        Integer wrongCount = (Integer) params.getOrDefault("wrongCount", 0);
        Integer refCount = (Integer) params.getOrDefault("refCount", 0);

        AnswerRecord record = new AnswerRecord();
        record.setUserId(userId);
        record.setPaperId(paperId);
        record.setStudentAnswer(details);
        record.setScore(correctCount * 100 / Math.max(1, correctCount + wrongCount + refCount));
        record.setRemark(correctCount + " 正确 / " + wrongCount + " 错误 / " + refCount + " 需自检");
        record.setCorrectCount(correctCount);
        record.setWrongCount(wrongCount);
        record.setRefCount(refCount);
        record.setDetails(details);
        answerRecordService.save(record);

        Map<String, Object> data = new HashMap<>();
        data.put("recordId", record.getId());
        data.put("score", record.getScore());
        data.put("remark", record.getRemark());
        return Result.success(data);
    }

    @Operation(summary = "提交答案并AI自动批改")
    @PostMapping("/submit")
    public Result<Map<String, Object>> submit(@RequestHeader("token") String token,
                                              @RequestBody Map<String, Object> params) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }

        Long paperId = Long.valueOf(params.get("paperId").toString());
        String studentAnswer = params.get("studentAnswer").toString();

        // 获取试卷内容
        ExamPaper paper = examPaperService.getById(paperId);
        String paperContent = paper != null ? paper.getContent() : "";

        // 调用 AI 批改
        Map<String, Object> gradeResult = aiService.gradeAnswer(paperContent, studentAnswer);

        // 保存答题记录
        AnswerRecord record = new AnswerRecord();
        record.setUserId(userId);
        record.setPaperId(paperId);
        record.setStudentAnswer(studentAnswer);
        record.setScore((Integer) gradeResult.getOrDefault("score", 0));
        record.setRemark((String) gradeResult.getOrDefault("remark", ""));
        answerRecordService.save(record);

        // 返回结果
        Map<String, Object> data = new HashMap<>();
        data.put("score", record.getScore());
        data.put("remark", record.getRemark());
        data.put("analysis", gradeResult.get("analysis"));
        return Result.success(data);
    }

    @Operation(summary = "查看答题记录")
    @GetMapping("/history")
    public Result<List<AnswerRecord>> history(@RequestHeader("token") String token) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        List<AnswerRecord> list = answerRecordService.lambdaQuery()
                .eq(AnswerRecord::getUserId, userId)
                .orderByDesc(AnswerRecord::getCreateTime)
                .list();
        return Result.success(list);
    }

    @Operation(summary = "删除答题记录")
    @PostMapping("/delete")
    public Result<Void> delete(@RequestHeader("token") String token, @RequestBody Map<String, Object> params) {
        Long userId = extractUserId(token);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        Long id = Long.valueOf(params.get("id").toString());
        AnswerRecord record = answerRecordService.getById(id);
        if (record != null && record.getUserId().equals(userId)) {
            answerRecordService.removeById(id);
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

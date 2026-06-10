package com.ai.postgraduate.service;

import com.ai.postgraduate.entity.AnswerRecord;
import com.ai.postgraduate.entity.ErrorQuestion;

import java.util.List;
import java.util.Map;

/**
 * AI 大模型服务接口
 */
public interface AiService {

    /**
     * 基于错题和答题记录进行诊断分析
     * @param errors 错题列表（含内容、错选、正确答案）
     * @param answerRecords 答题记录（含做题详情）
     * @param subject 学科
     * @return 包含 analysis(完整分析) 和 weakPoints(逗号分隔) 的 Map
     */
    Map<String, Object> diagnose(List<ErrorQuestion> errors, List<AnswerRecord> answerRecords, String subject);

    /**
     * 生成试题
     * @param subject 学科
     * @param weakPoints 薄弱知识点
     * @param questionTypes 题型配置，如 {"选择题": 3, "填空题": 3, "解答题": 2}
     * @return 包含结构化试题数据的 Map
     */
    Map<String, Object> generatePaper(String subject, String weakPoints, Map<String, Integer> questionTypes);

    /**
     * 批改答案，返回得分、评语和解析
     */
    Map<String, Object> gradeAnswer(String paperContent, String studentAnswer);

    /**
     * 识别错题图片，提取题干信息
     */
    Map<String, String> extractQuestionFromImage(byte[] imageBytes, String subject, String questionType);
}

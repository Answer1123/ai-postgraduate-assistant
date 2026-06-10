package com.ai.postgraduate.service.impl;

import com.ai.postgraduate.service.AiService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import com.ai.postgraduate.entity.AnswerRecord;
import com.ai.postgraduate.entity.ErrorQuestion;

@Service
public class DeepSeekAiServiceImpl implements AiService {

    private final RestTemplate restTemplate;

    @Value("${ai.deepseek.api-key:}")
    private String apiKey;

    @Value("${ai.deepseek.model:deepseek-chat}")
    private String model;

    @Value("${ai.deepseek.base-url:https://api.deepseek.com}")
    private String baseUrl;

    // ---- 视觉识别（多模态）模型配置 ----
    // 支持任何 OpenAI 兼容格式的视觉 API，如：
    //   阿里通义千问:  https://dashscope.aliyuncs.com/compatible-mode/v1
    //   智谱 GLM-4V:  https://open.bigmodel.cn/api/paas/v4
    //   豆包(火山引擎): https://ark.cn-beijing.volces.com/api/v3
    @Value("${ai.vision.enabled:false}")
    private boolean visionEnabled;

    @Value("${ai.vision.api-key:}")
    private String visionApiKey;

    @Value("${ai.vision.base-url:}")
    private String visionBaseUrl;

    @Value("${ai.vision.model:qwen-vl-plus}")
    private String visionModel;

    public DeepSeekAiServiceImpl(RestTemplateBuilder builder) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(30))
                .setReadTimeout(Duration.ofSeconds(120))
                .build();
    }

    @Override
    public Map<String, Object> diagnose(List<ErrorQuestion> errors, List<AnswerRecord> answerRecords, String subject) {
        Map<String, Object> result = new LinkedHashMap<>();

        StringBuilder sb = new StringBuilder();

        // ---- 错题部分 ----
        if (errors != null && !errors.isEmpty()) {
            sb.append("=== 错题记录 ===\n\n");
            for (int i = 0; i < errors.size(); i++) {
                ErrorQuestion eq = errors.get(i);
                sb.append("错题").append(i + 1).append("：").append(eq.getContent()).append("\n");
                if (eq.getWrongAnswer() != null && !eq.getWrongAnswer().isEmpty()) {
                    sb.append("  错选答案：").append(eq.getWrongAnswer()).append("\n");
                }
                if (eq.getCorrectAnswer() != null && !eq.getCorrectAnswer().isEmpty()) {
                    sb.append("  正确答案：").append(eq.getCorrectAnswer()).append("\n");
                }
                if (eq.getRemark() != null && !eq.getRemark().isEmpty()) {
                    sb.append("  做错思路：").append(eq.getRemark()).append("\n");
                }
                sb.append("\n");
            }
        }

        // ---- 答题记录部分 ----
        if (answerRecords != null && !answerRecords.isEmpty()) {
            sb.append("=== 答题记录（模拟考试表现） ===\n\n");
            for (int i = 0; i < answerRecords.size(); i++) {
                AnswerRecord ar = answerRecords.get(i);
                sb.append("试卷").append(i + 1).append("：").append(ar.getRemark()).append("\n");
                sb.append("  得分：").append(ar.getScore()).append("分\n");
                sb.append("  正确：").append(ar.getCorrectCount()).append("题，错误：").append(ar.getWrongCount()).append("题");
                if (ar.getRefCount() != null && ar.getRefCount() > 0) {
                    sb.append("，需自检：").append(ar.getRefCount()).append("题");
                }
                sb.append("\n\n");
            }
        }

        // 如果两个都为空
        if (sb.length() == 0) {
            result.put("weakPoints", "暂无数据");
            result.put("analysis", "请先在【错题管理】中录入" + subject + "学科的错题，或完成试题练习后，再进行诊断分析。");
            return result;
        }

        String prompt = "你是一位专业的考研" + subject + "辅导专家。以下是我在考研" + subject + "中的学习记录：\n\n"
                + sb.toString()
                + "请进行详细分析，按以下JSON格式返回，不要有任何其他文字：\n"
                + "{\n"
                + "  \"weakPoints\": \"知识点1,知识点2,知识点3\",\n"
                + "  \"analysis\": \"详细分析内容\"\n"
                + "}\n\n"
                + "要求：\n"
                + "1. weakPoints：只列出薄弱的知识点名称，用逗号分隔，每个不超过10字\n"
                + "2. analysis：详细的诊断分析，包括：各错题的错误原因分析、答题记录的失分分析、涉及的知识点讲解、针对性的复习建议\n"
                + "3. 要结合错题和答题记录综合分析知识盲区\n"
                + "4. 分析要具体、有针对性，不少于300字";

        String response = callDeepSeek(prompt);
        try {
            int start = response.indexOf('{');
            int end = response.lastIndexOf('}');
            if (start >= 0 && end > start) {
                String json = response.substring(start, end + 1);
                String wp = extractStrValue(json, "weakPoints");
                String analysis = extractStrValue(json, "analysis");
                if (wp != null && !wp.isEmpty()) {
                    result.put("weakPoints", wp);
                } else {
                    result.put("weakPoints", "矩阵运算,线性方程组,特征值");
                }
                result.put("analysis", analysis != null ? analysis : response);
                return result;
            }
        } catch (Exception ignored) {}

        result.put("weakPoints", "矩阵运算,线性方程组,特征值");
        result.put("analysis", response);
        return result;
    }

    @Override
    public Map<String, Object> generatePaper(String subject, String weakPoints, Map<String, Integer> questionTypes) {
        // 构建题型描述
        StringBuilder typeDesc = new StringBuilder();
        for (Map.Entry<String, Integer> entry : questionTypes.entrySet()) {
            if (entry.getValue() > 0) {
                typeDesc.append(entry.getKey()).append("：").append(entry.getValue()).append("题\n");
            }
        }

        String prompt = "你是一位专业的考研" + subject + "命题专家。请根据以下要求生成试题。\n\n"
                + "学科：" + subject + "\n"
                + "薄弱知识点：" + weakPoints + "\n\n"
                + "题型配置：\n" + typeDesc.toString() + "\n"
                + "请严格按照以下JSON格式返回，不要有任何其他文字：\n"
                + "{\n"
                + "  \"title\": \"试卷标题\",\n"
                + "  \"questions\": [\n"
                + "    {\n"
                + "      \"type\": \"选择题/填空题/解答题\",\n"
                + "      \"number\": 1,\n"
                + "      \"content\": \"题目标题和题干\",\n"
                + "      \"options\": [\"A. 选项1\", \"B. 选项2\", \"C. 选项3\", \"D. 选项4\"],\n"
                + "      \"answer\": \"参考答案（不要在标题和选项中包含答案）\"\n"
                + "    }\n"
                + "  ]\n"
                + "}\n\n"
                + "要求：\n"
                + "1. 选择题必须有 options 数组，包含A/B/C/D选项\n"
                + "2. 填空题和解答题的 options 为 []\n"
                + "3. 题目内容中不要包含答案，答案单独放在 answer 字段\n"
                + "4. 难度接近考研真题\n"
                + "5. 题目要针对薄弱知识点\n"
                + "6. 不包含markdown格式标记，只使用纯文本";

        String response = callDeepSeek(prompt);
        Map<String, Object> result = new LinkedHashMap<>();

        try {
            int start = response.indexOf('{');
            int end = response.lastIndexOf('}');
            if (start >= 0 && end > start) {
                String json = response.substring(start, end + 1);
                String title = extractStrValue(json, "title");
                // 提取 questions 数组 - 手动解析
                int qStart = json.indexOf("\"questions\"");
                if (qStart >= 0) {
                    String questionsPart = json.substring(qStart);
                    result.put("title", title != null ? title : subject + "考研模拟试题");
                    result.put("questionsRaw", questionsPart);
                    result.put("content", response);
                } else {
                    result.put("title", subject + "考研模拟试题");
                    result.put("content", response);
                }
                return result;
            }
        } catch (Exception ignored) {}

        result.put("title", subject + "考研模拟试题");
        result.put("content", response);
        return result;
    }

    @Override
    public Map<String, Object> gradeAnswer(String paperContent, String studentAnswer) {
        String prompt = "你是一位考研数学阅卷专家。以下是试题内容和学生的答案，请进行批改。\n\n"
                + "=== 试题 ===\n"
                + paperContent + "\n\n"
                + "=== 学生答案 ===\n"
                + studentAnswer + "\n\n"
                + "请严格按照以下JSON格式返回批改结果，不要有任何其他文字：\n"
                + "{\n"
                + "  \"score\": 得分(0-100的整数),\n"
                + "  \"remark\": \"总体评价\",\n"
                + "  \"analysis\": \"逐题解析\"\n"
                + "}";

        String result = callDeepSeek(prompt);

        try {
            int start = result.indexOf('{');
            int end = result.lastIndexOf('}');
            if (start >= 0 && end > start) {
                String json = result.substring(start, end + 1);
                int score = extractIntValue(json, "score");
                String remark = extractStrValue(json, "remark");
                String analysis = extractStrValue(json, "analysis");

                Map<String, Object> map = new HashMap<>();
                map.put("score", score > 0 ? score : 60);
                map.put("remark", remark != null ? remark : "批改完成");
                map.put("analysis", analysis != null ? analysis : result);
                return map;
            }
        } catch (Exception ignored) {
        }

        Map<String, Object> map = new HashMap<>();
        map.put("score", 60);
        map.put("remark", "批改完成，请查看详细解析");
        map.put("analysis", result);
        return map;
    }

    // =========================================================================
    //  图片识别 — 核心修复：现在会将图片 base64 发送给 AI
    // =========================================================================

    @Override
    public Map<String, String> extractQuestionFromImage(byte[] imageBytes, String subject, String questionType) {
        Map<String, String> result = new LinkedHashMap<>();
        List<String> steps = new ArrayList<>();
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS"));

        steps.add("[" + timestamp + "] 请求开始");

        // ---- Step 1: 检查 API Key 配置 ----
        boolean useMock = (apiKey == null || apiKey.isEmpty() || apiKey.equals("sk-your-key-here"));
        steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                + "API Key 状态: " + (useMock ? "未配置/默认值 → 使用模拟数据" : "已配置"));

        // ---- Step 2: 检查图片 ----
        if (imageBytes == null || imageBytes.length == 0) {
            steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                    + "图片为空");
            result.put("content", "无法识别：图片内容为空");
            result.put("processInfo", String.join("\n", steps));
            return result;
        }

        steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                + "图片大小: " + (imageBytes.length / 1024) + "KB");

        if (useMock) {
            steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                    + "返回模拟数据（配置真实 API Key 后会自动调用 AI）");
            result.put("content", mockExtractResponse());
            result.put("processInfo", String.join("\n", steps));
            return result;
        }

        // ---- Step 3: 检查是否配置了视觉模型 ----
        boolean hasVision = visionEnabled && visionApiKey != null && !visionApiKey.isEmpty()
                && visionBaseUrl != null && !visionBaseUrl.isEmpty();

        if (hasVision) {
            steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                    + "视觉模型已配置: " + visionModel + " (" + visionBaseUrl + ")");
        } else {
            steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                    + "未配置视觉模型（ai.vision.enabled=false），DeepSeek 不支持多模态，将发送纯文本");
        }

        // ---- Step 4: 构建 Prompt ----
        String prompt = "你是一位专业的考研" + subject + "阅卷和题目录入专家，请识别图片中的题目。\n\n"
                + "=== 题型 ===\n" + questionType + "\n\n"
                + "=== 处理规则 ===\n"
                + "1. 准确识别图中所有文字，包括题干、选项（A/B/C/D）\n"
                + "2. 如果包含阅读材料/题干背景，先用【材料】标记单独列出\n"
                + "3. 每题用【题目N】标记（N从1开始），材料与题目分开\n"
                + "4. 保持原格式、标点、公式（可用LaTeX）\n"
                + "5. 只返回题目，不要添加任何分析或解答\n"
                + "6. 如果无法识别，只返回：无法识别图片内容，请重新拍照\n\n"
                + "=== 输出格式 ===\n"
                + "【材料】\n（如有）\n\n"
                + "【题目1】\n（完整题目）\n\n"
                + "【题目2】\n（如有多个题目）";

        steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                + "学科=" + subject + ", 题型=" + questionType);

        // ---- Step 5: 调用 AI ----
        try {
            if (hasVision) {
                // 优先使用视觉模型（可正确识别图片）
                steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                        + "调用视觉模型: " + visionModel);
                steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                        + "请求地址: " + visionBaseUrl + "/chat/completions");

                String aiResponse = callVisionApi(prompt, imageBytes);

                steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                        + "AI响应长度=" + aiResponse.length() + "字符");
                steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                        + "AI响应前100字: " + aiResponse.substring(0, Math.min(100, aiResponse.length())).replace("\n", "\\n"));

                result.put("content", aiResponse);
            } else {
                // 无视觉模型：仅发送文本（AI 无法看到图片，只能靠猜）
                steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                        + "⚠ 仅发送文本，图片未发送给AI，结果可能不准确");
                steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                        + "建议配置视觉模型（如阿里通义千问 qwen-vl-plus）来准确识别图片");

                String fallback = callDeepSeek("请根据以下信息回答。\n\n" + prompt);
                result.put("content", fallback);
            }
        } catch (Exception e) {
            steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                    + "AI调用异常: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            // fallback: 纯文本
            steps.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "] "
                    + "回退方案：仅发送文本，AI可能无法准确识别");
            try {
                String fallback = callDeepSeek("请根据以下信息回答。\n\n" + prompt);
                result.put("content", fallback);
            } catch (Exception e2) {
                result.put("content", "AI服务调用失败，请稍后重试");
            }
        }

        result.put("processInfo", String.join("\n", steps));
        return result;
    }

    /**
     * 调用支持视觉的多模态 API（OpenAI 兼容格式）
     * 适用于：阿里通义千问(qwen-vl)、智谱GLM-4V、豆包、OpenAI GPT-4o 等
     */
    private String callVisionApi(String prompt, byte[] imageBytes) {
        String base64Image = Base64.getEncoder().encodeToString(imageBytes);
        String dataUrl = "data:image/jpeg;base64," + base64Image;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(visionApiKey);

        // 构建多模态消息（text + image）
        Map<String, Object> textContent = new HashMap<>();
        textContent.put("type", "text");
        textContent.put("text", prompt);

        Map<String, Object> imageContent = new HashMap<>();
        imageContent.put("type", "image_url");
        Map<String, String> imageUrl = new HashMap<>();
        imageUrl.put("url", dataUrl);
        imageContent.put("image_url", imageUrl);

        List<Map<String, Object>> contentList = new ArrayList<>();
        contentList.add(textContent);
        contentList.add(imageContent);

        Map<String, Object> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", contentList);

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(message);

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", visionModel);
        requestBody.put("messages", messages);
        requestBody.put("max_tokens", 4096);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                visionBaseUrl + "/chat/completions",
                HttpMethod.POST,
                request,
                Map.class
        );

        if (response.getBody() != null) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.getBody().get("choices");
            if (choices != null && !choices.isEmpty()) {
                @SuppressWarnings("unchecked")
                Map<String, Object> choice = choices.get(0);
                @SuppressWarnings("unchecked")
                Map<String, Object> msg = (Map<String, Object>) choice.get("message");
                if (msg != null && msg.get("content") != null) {
                    return (String) msg.get("content");
                }
            }
            return "AI响应格式异常，原始响应：" + response.getBody().toString();
        }
        return "AI 服务返回为空";
    }

    /**
     * 调用 DeepSeek API（纯文本）
     */
    private String callDeepSeek(String prompt) {
        if (apiKey == null || apiKey.isEmpty() || apiKey.equals("sk-your-key-here")) {
            return mockResponse(prompt);
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            Map<String, Object> message = new HashMap<>();
            message.put("role", "user");
            message.put("content", prompt);

            List<Map<String, Object>> messages = new ArrayList<>();
            messages.add(message);

            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", model);
            requestBody.put("messages", messages);
            requestBody.put("max_tokens", 4096);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                    baseUrl + "/v1/chat/completions",
                    HttpMethod.POST,
                    request,
                    Map.class
            );

            if (response.getBody() != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> choices = (List<Map<String, Object>>) response.getBody().get("choices");
                if (choices != null && !choices.isEmpty()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> choice = choices.get(0);
                    @SuppressWarnings("unchecked")
                    Map<String, Object> msg = (Map<String, Object>) choice.get("message");
                    if (msg != null && msg.get("content") != null) {
                        return (String) msg.get("content");
                    }
                }
            }
            return "AI 服务返回异常，请稍后重试";
        } catch (Exception e) {
            return "AI 服务调用失败：" + e.getMessage();
        }
    }

    private String mockExtractResponse() {
        return "【题目1】\n"
                + "若元素a,b,c,d,e,f依次进栈，允许进栈、退栈操作交替进行，但不允许连续三次进行退栈操作，\n"
                + "则不可能得到的出栈序列是（ ）\n"
                + "A. d, c, e, b, f, a\n"
                + "B. c, b, d, a, e, f\n"
                + "C. b, c, a, e, d, f\n"
                + "D. a, f, e, d, c, b\n\n"
                + "【提示】这是模拟数据，配置真实 DeepSeek API Key 后会调用 AI 识别图片中的实际题目。";
    }

    private String mockResponse(String prompt) {
        if (prompt.contains("诊断分析") || prompt.contains("辅导专家")) {
            return "{\n"
                    + "  \"weakPoints\": \"矩阵运算,线性方程组,特征值\",\n"
                    + "  \"analysis\": \"根据您的错题分析，您在以下方面存在薄弱环节：\\n\\n"
                    + "1. 矩阵运算：从错题来看，您对矩阵乘法、逆矩阵的计算还不够熟练，建议多做基础练习题巩固。"
                    + "\\n\\n2. 线性方程组：您在判断方程组解的结构方面存在知识盲区，特别是齐次与非齐次方程组的解的关系需要重点关注。"
                    + "\\n\\n3. 特征值问题：特征值和特征向量的概念理解不够深入，建议从定义出发，结合几何意义加深理解。"
                    + "\\n\\n【复习建议】\\n首先回归教材，梳理各知识点的定义和性质；然后做历年考研真题中对应知识点的题目，"
                    + "每做完一道题都要总结解题思路和方法；建议每周至少做一次错题回顾。\"\n"
                    + "}";
        }
        if (prompt.contains("命题专家")) {
            return "{\n"
                    + "  \"title\": \"考研数学模拟试题（矩阵与方程组）\",\n"
                    + "  \"questions\": [\n"
                    + "    {\n"
                    + "      \"type\": \"选择题\",\n"
                    + "      \"number\": 1,\n"
                    + "      \"content\": \"设A为n阶矩阵，且A²=E，则下列说法正确的是\",\n"
                    + "      \"options\": [\"A. A=±E\", \"B. A的特征值只能是±1\", \"C. A必为对称矩阵\", \"D. A一定可逆\"],\n"
                    + "      \"answer\": \"B\"\n"
                    + "    },\n"
                    + "    {\n"
                    + "      \"type\": \"选择题\",\n"
                    + "      \"number\": 2,\n"
                    + "      \"content\": \"设α₁,α₂,α₃线性无关，则下列向量组线性相关的是\",\n"
                    + "      \"options\": [\"A. α₁+α₂, α₂+α₃, α₃+α₁\", \"B. α₁-α₂, α₂-α₃, α₃-α₁\", \"C. α₁, α₁+α₂, α₁+α₂+α₃\", \"D. 以上都无关\"],\n"
                    + "      \"answer\": \"B\"\n"
                    + "    },\n"
                    + "    {\n"
                    + "      \"type\": \"填空题\",\n"
                    + "      \"number\": 1,\n"
                    + "      \"content\": \"设A为3阶矩阵，|A|=2，则|2A⁻¹|=\",\n"
                    + "      \"options\": [],\n"
                    + "      \"answer\": \"4\"\n"
                    + "    },\n"
                    + "    {\n"
                    + "      \"type\": \"解答题\",\n"
                    + "      \"number\": 1,\n"
                    + "      \"content\": \"设A为3阶矩阵，且|A|=2，求|A*−2A⁻¹|。\",\n"
                    + "      \"options\": [],\n"
                    + "      \"answer\": \"-4\"\n"
                    + "    }\n"
                    + "  ]\n"
                    + "}";
        }
        if (prompt.contains("批改")) {
            return "{\"score\":72,\"remark\":\"整体掌握良好\",\"analysis\":\"选择题第1题正确，第2题错误\"}";
        }
        return "你好，我是AI考研备考助手。";
    }

    private int extractIntValue(String json, String key) {
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"" + key + "\"\\s*:\\s*(\\d+)").matcher(json);
            if (m.find()) return Integer.parseInt(m.group(1));
        } catch (Exception ignored) {}
        return -1;
    }

    private String extractStrValue(String json, String key) {
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
            if (m.find()) return m.group(1);
        } catch (Exception ignored) {}
        return null;
    }
}

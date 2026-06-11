package com.ai.postgraduate.service.impl;

import com.ai.postgraduate.service.WeChatService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class WeChatServiceImpl implements WeChatService {

    @Value("${wechat.app-id}")
    private String appId;

    @Value("${wechat.app-secret}")
    private String appSecret;

    @Value("${wechat.code2session-url}")
    private String code2sessionUrl;

    @Override
    public String getOpenid(String code) {
        String url = String.format("%s?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code",
                code2sessionUrl, appId, appSecret, code);

        RestTemplate restTemplate = new RestTemplate();
        String response = restTemplate.getForObject(url, String.class);

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode json = mapper.readTree(response);
            if (json.has("openid")) {
                return json.get("openid").asText();
            }
            // 如果获取失败，打印错误信息并返回null
            System.err.println("获取openid失败: " + response);
            return null;
        } catch (Exception e) {
            System.err.println("解析微信响应失败: " + e.getMessage());
            return null;
        }
    }
}
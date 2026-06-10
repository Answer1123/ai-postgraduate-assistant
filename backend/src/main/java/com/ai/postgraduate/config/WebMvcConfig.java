package com.ai.postgraduate.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 使用绝对路径，与 UploadController 中路径解析逻辑保持一致
        String basePath = System.getProperty("user.dir") + File.separator;
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + basePath + "uploads/");
    }
}

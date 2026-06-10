package com.ai.postgraduate.service.impl;

import com.ai.postgraduate.entity.ErrorQuestion;
import com.ai.postgraduate.mapper.ErrorQuestionMapper;
import com.ai.postgraduate.service.ErrorQuestionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

@Service
public class ErrorQuestionServiceImpl extends ServiceImpl<ErrorQuestionMapper, ErrorQuestion> implements ErrorQuestionService {
}

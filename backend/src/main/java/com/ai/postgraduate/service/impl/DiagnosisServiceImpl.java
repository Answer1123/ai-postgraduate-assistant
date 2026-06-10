package com.ai.postgraduate.service.impl;

import com.ai.postgraduate.entity.Diagnosis;
import com.ai.postgraduate.mapper.DiagnosisMapper;
import com.ai.postgraduate.service.DiagnosisService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

@Service
public class DiagnosisServiceImpl extends ServiceImpl<DiagnosisMapper, Diagnosis> implements DiagnosisService {
}

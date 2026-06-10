package com.ai.postgraduate.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("error_question")
public class ErrorQuestion {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String content;
    private String subject;
    private String questionType;
    private String wrongAnswer;
    private String correctAnswer;
    private String remark;
    private String imageUrl;
    private LocalDateTime createTime;
}

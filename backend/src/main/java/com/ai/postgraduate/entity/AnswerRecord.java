package com.ai.postgraduate.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("answer_record")
public class AnswerRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long paperId;
    private String studentAnswer;
    private Integer score;
    private String remark;
    private Integer correctCount;
    private Integer wrongCount;
    private Integer refCount;
    private String details;
    private LocalDateTime createTime;
}

package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * question bank table quiz_question Entity
 *
 * Storage AI Generated and manually entered Exercises, Support multiple choice questions / Fill in the blanks / Short answer questions /code question.
 * Question passed knowledge_points JSON Field association knowledge points.
 *
 * @author edu-agent
 */
public class QuizQuestion extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** Primary key ID */
    private Long id;

    /** Question type: single_choice / multi_choice / fill_blank / short_answer / code */
    private String questionType;

    /** Question text */
    private String stem;

    /** Options JSON (For multiple choice questions, such as ["A. xxx", "B. xxx"]) */
    private String options;

    /** Correct answer */
    private String answer;

    /** Answer explanation */
    private String explanation;

    /** Difficulty: easy / medium / hard */
    private String difficulty;

    /** Related knowledge points JSON array */
    private String knowledgePoints;

    /** Source: AI_GENERATED / MANUAL / IMPORTED */
    private String source;

    /** Historical accuracy (Dynamic updates) */
    private java.math.BigDecimal correctRate;

    /** Status: 0= Enabled 1= Disabled */
    private String status;

    /** Creator (Default "AI") */
    private String createBy;

    /** Creation time */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    /** Update time */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    // ===== getters/setters =====

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getQuestionType() { return questionType; }
    public void setQuestionType(String questionType) { this.questionType = questionType; }

    public String getStem() { return stem; }
    public void setStem(String stem) { this.stem = stem; }

    public String getOptions() { return options; }
    public void setOptions(String options) { this.options = options; }

    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getKnowledgePoints() { return knowledgePoints; }
    public void setKnowledgePoints(String knowledgePoints) { this.knowledgePoints = knowledgePoints; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public java.math.BigDecimal getCorrectRate() { return correctRate; }
    public void setCorrectRate(java.math.BigDecimal correctRate) { this.correctRate = correctRate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String getCreateBy() { return createBy; }
    @Override
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    @Override
    public Date getCreateTime() { return createTime; }
    @Override
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    @Override
    public Date getUpdateTime() { return updateTime; }
    @Override
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("questionType", getQuestionType())
            .append("stem", getStem())
            .append("difficulty", getDifficulty())
            .append("source", getSource())
            .toString();
    }
}

package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.QuizQuestion;
import com.ruoyi.system.domain.QuizQuestionQuery;
import com.ruoyi.system.domain.StudentQuizQuestion;

/**
 * question bank table Mapper Interface
 *
 * Support: Insert question, According to knowledge points / Difficulty query, Batch insert.
 *
 * @author edu-agent
 */
public interface QuizQuestionMapper
{
    /**
     * Insert a question
     *
     * @param question Question entity
     * @return Number of rows inserted
     */
    public int insertQuestion(QuizQuestion question);

    /**
     * Query questions based on knowledge points and difficulty
     *
     * @param difficulty Difficulty (null= No limit)
     * @param limit Maximum number of results
     * @return Question list
     */
    public List<QuizQuestion> selectByDifficulty(String difficulty, int limit);

    /**
     * According to ID Query question
     */
    public QuizQuestion selectQuestionById(Long id);

    /**
     * Update question accuracy rate (Dynamic adjustment after answering the question)
     */
    public int updateCorrectRate(Long id, java.math.BigDecimal correctRate);

    /** Learner-safe, paged question-bank query. */
    List<StudentQuizQuestion> selectStudentQuestions(@Param("query") QuizQuestionQuery query);

    long countStudentQuestions(@Param("query") QuizQuestionQuery query);

    StudentQuizQuestion selectStudentQuestionById(Long id);

    /** Used only when restoring an already-created learner session. */
    StudentQuizQuestion selectStudentQuestionByIdIncludingDisabled(Long id);

    List<String> selectStudentQuestionTypes();

    List<String> selectStudentDifficulties();

    List<String> selectStudentKnowledgePointJsons();
}

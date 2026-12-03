package com.ruoyi.web.controller.system;

import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Date;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.QuizQuestion;
import com.ruoyi.system.domain.QuizRecord;
import com.ruoyi.system.mapper.QuizQuestionMapper;
import com.ruoyi.system.mapper.QuizRecordMapper;
import com.ruoyi.system.service.IEduQuizPracticeService;
import com.ruoyi.system.ai.service.ConversationService;
import dev.langchain4j.model.chat.ChatModel;

import java.math.BigDecimal;
import java.util.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client question bank Controller - Practice / exam / and submit / records
 *
 * @author edu-agent
 */
@RestController
@RequestMapping("/edu/quiz")
public class EduQuizController extends BaseController {

    private static final Logger log = LoggerFactory.getLogger(EduQuizController.class);
    private static final int MAX_TIME_SPENT_SECONDS = 8 * 60 * 60;
    private static final Set<String> OBJECTIVE_QUESTION_TYPES = Set.of(
        "single_choice", "multi_choice", "fill_blank");

    @Autowired
    private QuizQuestionMapper quizQuestionMapper;

    @Autowired
    private QuizRecordMapper quizRecordMapper;

    @Autowired
    private IEduQuizPracticeService quizPracticeService;

    @Autowired(required = false)
    private ChatModel chatModel;

    @Autowired
    private ConversationService conversationService;

    /**
     * Get questions in batches according to ID list
     */
    @GetMapping("/user/list")
    public AjaxResult userList(@RequestParam(required = false) String ids) {
        List<QuizQuestion> questions = new ArrayList<>();
        if (ids != null && !ids.isEmpty()) {
            for (String idStr : ids.split(",")) {
                try {
                    QuizQuestion q = quizQuestionMapper.selectQuestionById(Long.parseLong(idStr.trim()));
                    if (q != null && "0".equals(q.getStatus())) questions.add(q);
                } catch (NumberFormatException ignored) {}
            }
        }
        // If there is no ids, the most recent 20 question will be returned.
        if (questions.isEmpty() && (ids == null || ids.isEmpty())) {
            questions = quizQuestionMapper.selectByDifficulty(null, 20);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (QuizQuestion question : questions) {
            result.add(toUserQuestion(question));
        }
        return success(result);
    }

    /** Single question details */
    @GetMapping("/detail/{id}")
    public AjaxResult detail(@PathVariable Long id) {
        QuizQuestion q = quizQuestionMapper.selectQuestionById(id);
        if (q != null && "0".equals(q.getStatus())) {
            return success(toUserQuestion(q));
        }
        return error("Question not found");
    }

    /** Submit and grade an answer */
    @PostMapping("/submit")
    public AjaxResult submit(@RequestBody Map<String, Object> body) {
        Long userId = SecurityUtils.getUserId();
        if (body == null || body.get("questionId") == null) {
            return error("A question is required");
        }

        Long questionId;
        try {
            questionId = Long.valueOf(body.get("questionId").toString());
        } catch (NumberFormatException e) {
            return error("Invalid question ID");
        }
        String userAnswer = (String) body.getOrDefault("userAnswer", "");
        String sessionId = (String) body.getOrDefault("sessionId", "");
        Integer timeSpent;
        try {
            timeSpent = parseTimeSpent(body.get("timeSpent"));
        } catch (IllegalArgumentException e) {
            return error(e.getMessage());
        }

        QuizQuestion question = quizQuestionMapper.selectQuestionById(questionId);
        if (question == null || !"0".equals(question.getStatus())) return error("Question not found");

        // Correction: Compare standard answers (ignoring spaces and case)
        String correctAnswer = question.getAnswer();
        boolean pendingReview = !OBJECTIVE_QUESTION_TYPES.contains(question.getQuestionType());
        Boolean isCorrect = pendingReview ? null
            : cleanAnswer(userAnswer).equalsIgnoreCase(cleanAnswer(correctAnswer));

        // Write answer record
        QuizRecord record = new QuizRecord();
        record.setUserId(userId);
        record.setQuestionId(questionId);
        record.setSessionId(sessionId);
        record.setUserAnswer(userAnswer);
        record.setIsCorrect(isCorrect);
        record.setScore(isCorrect == null ? null
            : (isCorrect ? new BigDecimal("100") : BigDecimal.ZERO));
        record.setTimeSpentSec(timeSpent);
        record.setAnswerTime(new Date());
        quizRecordMapper.insertRecord(record);

        // Record answering behavior (record silently, failure does not affect the main process)
        try {
            if (behaviorTool != null) {
                behaviorTool.logBehavior(userId, "ANSWER_QUIZ", "quiz",
                        questionId, sessionId, timeSpent);
            }
        } catch (Exception ignore) { /* rowas Recordfaileddoes not block */ }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("isCorrect", isCorrect);
        result.put("pendingReview", pendingReview);
        result.put("correctAnswer", correctAnswer);
        result.put("explanation", question.getExplanation());
        result.put("questionType", question.getQuestionType());
        return success(result);
    }

    /** Answer record */
    @GetMapping("/records")
    public AjaxResult records(@RequestParam(defaultValue = "50") int limit) {
        int safeLimit = Math.max(1, Math.min(100, limit));
        return success(quizRecordMapper.selectByUser(SecurityUtils.getUserId(), safeLimit));
    }

    /** Answer statistics */
    @GetMapping("/stats")
    public AjaxResult stats() {
        return success(quizRecordMapper.selectStats(SecurityUtils.getUserId()));
    }

    // ================================================================
    // AI Guided explanation
    // ================================================================

    /** Learning Behavior Tracking Tool – Record answering behavior */
    @Autowired(required = false)
    private com.ruoyi.system.ai.tool.BehaviorTool behaviorTool;

    /** AI Guided explanation */
    @PostMapping("/ai-explain")
    public AjaxResult aiExplain(@RequestBody Map<String, Object> body) {
        Long questionId = Long.valueOf(body.get("questionId").toString());
        String userExplanation = (String) body.getOrDefault("userExplanation", "");
        String practiceSessionId = (String) body.getOrDefault("sessionId", "");

        QuizQuestion q = quizQuestionMapper.selectQuestionById(questionId);
        Long userId = SecurityUtils.getUserId();
        if (q == null) {
            return error("Question not found");
        }
        if (practiceSessionId == null || practiceSessionId.isBlank()) {
            return error("Submit an answer in the practice session before requesting an explanation");
        }
        quizPracticeService.requireSubmittedQuestion(userId, practiceSessionId, questionId);
        String prompt = String.format("""
            Provide a guided educational explanation: first ask the student a question to think about,
            then give a hint, and only then provide the full solution. Do not reveal the answer in the first sentence.
            Question: %s
            Correct option or answer: %s
            """, q.getStem(), q.getAnswer());

        String explanation = chatModel != null ? chatModel.chat(prompt) : "AI service is temporarily unavailable";
        return success(Map.of("explanation", explanation));
    }

    private String cleanAnswer(String s) {
        return s.trim().replaceAll("\\s+", "").toUpperCase();
    }

    /**
     * Only returns fields needed before a learner submits an answer. The answer and
     * explanation remain available solely from the submit response.
     */
    private Map<String, Object> toUserQuestion(QuizQuestion question) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", question.getId());
        result.put("questionType", question.getQuestionType());
        result.put("stem", question.getStem());
        result.put("options", question.getOptions());
        result.put("difficulty", question.getDifficulty());
        result.put("knowledgePoints", question.getKnowledgePoints());
        return result;
    }

    /**
     * The client reports the elapsed time in seconds; default values are allowed to be compatible with old clients, but negative numbers, non-integers, and unusually long records are rejected.
     */
    private int parseTimeSpent(Object rawTimeSpent) {
        if (rawTimeSpent == null) {
            return 0;
        }

        final int seconds;
        try {
            seconds = new BigDecimal(rawTimeSpent.toString()).intValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException("Answer duration must be an integer number of seconds");
        }

        if (seconds < 0 || seconds > MAX_TIME_SPENT_SECONDS) {
            throw new IllegalArgumentException("Answer duration must be between 0 and " + MAX_TIME_SPENT_SECONDS + " seconds");
        }
        return seconds;
    }
}

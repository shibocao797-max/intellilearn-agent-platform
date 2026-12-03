package com.ruoyi.system.ai.agent;

import com.ruoyi.system.ai.graph.EducationState;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AgentLanguagePolicyTest
{
    private EducationState state()
    {
        return new EducationState(Map.of(
            EducationState.USER_MESSAGE, "Explain binary trees",
            EducationState.ENTITIES, "{}",
            EducationState.PROFILE_JSON, "{}"));
    }

    @Test
    void questionsDefaultToChineseWithoutChangingTheStructuredContract()
    {
        String prompt = new QuizGenAgent().buildSystemPrompt(state());
        assertTrue(prompt.contains("Simplified Chinese"));
        assertTrue(prompt.contains("explicitly requests another language"));
        assertTrue(prompt.contains("\"type\": \"single_choice\""));
        assertTrue(prompt.contains("\"difficulty\": \"easy\""));
        assertFalse(prompt.contains("explanations in English"));
    }

    @Test
    void mindMapLabelsUseChineseWhilePlantUmlSyntaxRemainsIntact()
    {
        String prompt = new MindmapGenAgent().buildSystemPrompt(state());
        assertTrue(prompt.contains("Simplified Chinese"));
        assertTrue(prompt.contains("@startmindmap"));
        assertTrue(prompt.contains("@endmindmap"));
        assertFalse(prompt.contains("node labels in English"));
    }

    @Test
    void codeExamplesUseChineseExplanationAndPreserveProgrammingIdentifiers()
    {
        String prompt = new CodeCaseGenAgent().buildSystemPrompt(state());
        assertTrue(prompt.contains("Simplified Chinese"));
        assertTrue(prompt.contains("identifiers"));
        assertTrue(prompt.contains("main"));
        assertFalse(prompt.contains("English comments"));
    }
}

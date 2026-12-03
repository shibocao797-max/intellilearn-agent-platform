package com.ruoyi.system.ai.agent;

import com.ruoyi.system.ai.graph.EducationState;
import com.ruoyi.system.ai.tool.KnowledgeTool;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentEnglishCompatibilityTest {
    @ParameterizedTest
    @ValueSource(strings = {"educational video", "Real Video", "VIDEO file", "mp4",
            "\u771f\u5b9e\u89c6\u9891", "\u6559\u5b66\u89c6\u9891", "\u77ed\u89c6\u9891",
            "\u89c6\u9891\u6587\u4ef6", "\u6587\u751f\u89c6\u9891", "\u56fe\u751f\u89c6\u9891"})
    void videoRequestsRetainEnglishAndLegacyMatching(String request) {
        assertTrue(new VideoGenAgent().shouldGenerate(state(request, "{}")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"image", "Illustration", "KEYFRAME", "\u56fe\u7247", "\u63d2\u56fe", "\u5173\u952e\u5e27"})
    void imageRequestsRetainEnglishAndLegacyMatching(String request) {
        assertTrue(new ImageGenAgent().shouldGenerate(state(request, "{}")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Animation", "VIDEO", "visualization", "\u52a8\u753b", "\u89c6\u9891", "\u53ef\u89c6\u5316"})
    void animationRequestsRetainEnglishAndLegacyMatching(String request) {
        assertTrue(new AnimationGenAgent().shouldGenerate(state(request, "{}")));
    }

    @Test
    void codePromptKeepsTopicAndLanguageInTheirOriginalRoles() {
        EducationState state = new EducationState(Map.of(EducationState.ENTITIES,
                "{\"topic\":\"binary search\",\"language\":\"Java\"}"));
        assertEquals("Generate an educational code example about binary search in Java.",
                new CodeCaseGenAgent().buildUserPrompt(state));
    }

    @Test
    void readingScoreAcceptsPromptHeadingsAndLowercaseDescriptions() {
        ReadingExpandAgent agent = new ReadingExpandAgent();
        String padding = "Reference material. ".repeat(35);
        assertEquals(1.0, agent.validate("Reading order\nsuitability\nunverified\n" + padding), 0.001);
        assertEquals(1.0, agent.validate("\u9605\u8bfb\u987a\u5e8f\n\u9002\u5408\u7a0b\u5ea6\n\u5f85\u6838\u9a8c\n" + padding), 0.001);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Unverified", "unverified", "\u5f85\u6838\u9a8c"})
    void unverifiedReadingKeepsTheSameReviewRisk(String marker) throws Exception {
        assertEquals("medium", review("reading", marker, "{}").get("hallucinationRisk"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"visual", "Visual", "\u89c6\u89c9\u578b"})
    void visualProfilesKeepTheSameReviewFit(String preference) throws Exception {
        assertEquals("Matches a visual preference", review("image", "", preference).get("profileFit"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"hands-on", "practical", "\u52a8\u624b\u578b", "\u5b9e\u8df5"})
    void practicalProfilesKeepTheSameReviewFit(String preference) throws Exception {
        assertEquals("Matches a hands-on practice preference", review("code", "", preference).get("profileFit"));
    }

    private static Map<String, Object> review(String type, String marker, String profile) throws Exception {
        QualityReviewAgent agent = new QualityReviewAgent();
        Field knowledge = QualityReviewAgent.class.getDeclaredField("knowledgeTool");
        knowledge.setAccessible(true);
        knowledge.set(agent, new KnowledgeTool() {
            @Override
            public List<Map<String, Object>> retrieveEvidence(String query, int topK) {
                return List.of();
            }
        });
        return agent.review(state("binary search", profile), List.of(Map.of(
                "agentName", "readingExpand", "resourceType", type,
                "content", "# binary search\n" + marker + "\nExplanation. ".repeat(30),
                "success", true, "quality", 0.9))).get(0);
    }

    private static EducationState state(String request, String profile) {
        return new EducationState(Map.of(EducationState.USER_MESSAGE, request,
                EducationState.PROFILE_JSON, profile));
    }
}

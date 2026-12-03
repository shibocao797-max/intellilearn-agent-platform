package com.ruoyi.system.ai.agent;

import com.ruoyi.system.ai.graph.EducationState;
import dev.langchain4j.model.chat.ChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.List;

import org.springframework.stereotype.Component;

/**
 * Code example generation agent with explanations adapted to the response language.
 *
 * @author edu-agent
 */
@Component
public class CodeCaseGenAgent implements ResourceGenAgent {

    private static final Logger log = LoggerFactory.getLogger(CodeCaseGenAgent.class);

    @Autowired
    private ChatModel chatModel;

    @Autowired
    private com.ruoyi.system.ai.tool.CodeTool codeTool;

    @Override public String agentName() { return "codeGen"; }
    @Override public String resourceType() { return "code"; }
    @Override public String displayName() { return "Code examples"; }
    @Override public String agentRole() { return "Generate educational code examples with explanatory comments, highlighting pitfalls and best practices"; }
    @Override public String[] capabilities() { return new String[]{"Code generation", "Learning through comments", "Pitfall annotations", "Best practices"}; }
    @Override public String[] tools() { return new String[]{"ChatModel"}; }

    @Override
    public boolean shouldGenerate(EducationState state) {
        // Generate code only for programming-related topics.
        String entities = state.entitiesJson();
        return entities.contains("Python") || entities.contains("Java")
                || (entities.contains("code") || entities.contains("\u4ee3\u7801")) || (entities.contains("programming") || entities.contains("\u7f16\u7a0b"));
    }

    @Override
    public String buildSystemPrompt(EducationState state) {
        String language = extractLanguage(state);
        String topic = extractTopic(state);
        String difficulty = extractDifficulty(state);
        String weakPoints = extractWeakPoints(state);

        return String.format("""
            You are an expert programming educator in %s. Write an educational code example for %s.
            Write explanations and educational code comments in Simplified Chinese unless the user explicitly requests another language.
            Preserve programming-language syntax, API names, identifiers, and executable examples.

            ## Learner background
            - Difficulty level: %s
            - Weak points: %s

            ## Output requirements
            Use the following structure, separating sections with Markdown headings:

            ### Problem description
            （Clearly describe the problem or scenario in 1-2 sentences）

            ### Solution approach
            （Explain the approach in 3-5 points, one per line）

            ### Complete code
            Provide complete educational code with comments in the requested response language:
            - Add comments to key lines, explaining **why** the code is written this way rather than restating the syntax
            - Include a complete entry point (main or if __name__ == '__main__')
            - Add a comment at the end showing the expected output
            - Mark 3-5 common pitfalls at the relevant locations using `# [Pitfall]`
            - Use meaningful variable names, not a/b/c
            - Follow the best practices of the %s community

            ### Key concepts
            （List 3-5 core concepts covered by this example）

            ### Test cases
            （Provide 2-3 test cases with inputs and expected outputs）
            """, language, topic, difficulty, weakPoints, language);
    }

    @Override
    public String buildUserPrompt(EducationState state) {
        String topic = extractTopic(state);
        String language = extractLanguage(state);
        return String.format("Generate an educational code example about %s in %s.", topic, language);
    }

    @Override
    public String generate(EducationState state) {
        log.info("CodeCaseGenAgent Starting code generation...");
        String systemPrompt = buildSystemPrompt(state);
        String userPrompt = buildUserPrompt(state);

        return chatModel.chat(List.of(
                dev.langchain4j.data.message.SystemMessage.from(systemPrompt),
                dev.langchain4j.data.message.UserMessage.from(userPrompt)
        )).aiMessage().text();
    }

    @Override
    public String persist(EducationState state, String result) {
        String topic = extractTopic(state);
        String language = extractLanguage(state);

        Long resourceId = codeTool.saveCodeExample(topic, language, result, "Code examples", state.userId());
        log.info("CodeCaseGenAgent codePersisted: edu_resource.id={}, topic={}, userId={}",
                resourceId, topic, state.userId());
        return "code:" + resourceId;
    }

    // === Helper methods ===
    private String extractTopic(EducationState state) {
        try {
            return com.alibaba.fastjson2.JSON.parseObject(state.entitiesJson()).getString("topic");
        } catch (Exception e) { return state.userMessage(); }
    }

    private String extractLanguage(EducationState state) {
        String entities = state.entitiesJson();
        if (entities.contains("Python")) return "Python";
        if (entities.contains("Java")) return "Java";
        if (entities.contains("C++") || entities.contains("Cpp")) return "C++";
        if (entities.contains("JavaScript") || entities.contains("JS")) return "JavaScript";
        return "Python";  // Default
    }

    private String extractDifficulty(EducationState state) {
        try {
            return com.alibaba.fastjson2.JSON.parseObject(state.entitiesJson()).getString("difficulty");
        } catch (Exception e) { return "medium"; }
    }

    private String extractWeakPoints(EducationState state) {
        String profile = state.profileJson();
        if (profile != null && profile.contains("weakPoints")) {
            try {
                var json = com.alibaba.fastjson2.JSON.parseObject(profile);
                var dims = json.getJSONObject("dimensions");
                if (dims != null) {
                    var wp = dims.getJSONObject("weakPoints");
                    if (wp != null && wp.getJSONArray("value") != null)
                        return wp.getJSONArray("value").toString();
                }
            } catch (Exception ignored) {}
        }
        return "To be identified";
    }
}

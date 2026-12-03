package com.ruoyi.system.ai.agent;

/**
 * Common base interface for educational agents.
 *
 * All agents (profiles, resource generation, path planning, tutoring) implement this interface
 * for consistent management and competition demonstrations.
 *
 * @author edu-agent
 */
public interface EduAgent {

    /** Unique agent identifier, such as "textReply"、"docGen" */
    String agentName();

    /** English display name, such as "Text reply agent" or "Document generation agent". */
    String displayName();

    /** Agent role description, such as "Build a dynamic profile from learning characteristics extracted from conversations" */
    String agentRole();

    /** Agent capabilities, such as ["Text Q&A", "Concept explanations", "Knowledge organization"] */
    String[] capabilities();

    /** Tools used by the agent, such as ["ChatModel", "ProfileTool", "MySqlSaver"] */
    String[] tools();
}

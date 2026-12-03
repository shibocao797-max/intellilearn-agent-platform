package com.ruoyi.system.ai.model;

/**
 * Generated resource: a single resource returned by ResourceGenerate SubGraph.
 *
 * @author edu-agent
 */
public class GeneratedResource {

    /** Agent name */
    private String agentName;

    /** Resource type corresponding to edu_resource.type */
    private String resourceType;

    /** Display name */
    private String displayName;

    /** Persisted ID or URL */
    private String persistedId;

    /** Generation quality score from 0.0 to 1.0 */
    private double quality;

    /** Generation duration in milliseconds */
    private long durationMs;

    /** Raw generated content (documents/questions/code) */
    private String content;

    /** Whether generation succeeded */
    private boolean success;

    /** Error information on failure */
    private String error;

    // === Static factories ===

    public static GeneratedResource success(String agentName, String resourceType,
                                              String displayName, String persistedId,
                                              double quality, long durationMs, String content) {
        GeneratedResource r = new GeneratedResource();
        r.agentName = agentName;
        r.resourceType = resourceType;
        r.displayName = displayName;
        r.persistedId = persistedId;
        r.quality = quality;
        r.durationMs = durationMs;
        r.content = content;
        r.success = true;
        r.error = null;
        return r;
    }

    public static GeneratedResource failure(String agentName, String resourceType,
                                              String displayName, String error) {
        GeneratedResource r = new GeneratedResource();
        r.agentName = agentName;
        r.resourceType = resourceType;
        r.displayName = displayName;
        r.quality = 0.0;
        r.success = false;
        r.error = error;
        return r;
    }

    // === getters/setters ===

    public String getAgentName() { return agentName; }
    public void setAgentName(String agentName) { this.agentName = agentName; }
    public String getResourceType() { return resourceType; }
    public void setResourceType(String resourceType) { this.resourceType = resourceType; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getPersistedId() { return persistedId; }
    public void setPersistedId(String persistedId) { this.persistedId = persistedId; }
    public double getQuality() { return quality; }
    public void setQuality(double quality) { this.quality = quality; }
    public long getDurationMs() { return durationMs; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }
    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}

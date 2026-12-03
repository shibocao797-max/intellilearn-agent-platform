package com.ruoyi.system.ai.agent;

import com.ruoyi.system.ai.graph.EducationState;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Resource generation agent registry.
 *
 * Spring Discover ResourceGenAgent implementations through constructor-injected lists.
 * Add agents by implementing ResourceGenAgent and annotating with @Component; no registry changes are needed.
 *
 * @author edu-agent
 */
@Component
public class ResourceAgentRegistry {

    private final Map<String, ResourceGenAgent> agentMap = new LinkedHashMap<>();

    /**
     * Spring Inject all ResourceGenAgent implementations.
     */
    public ResourceAgentRegistry(List<ResourceGenAgent> agents) {
        for (ResourceGenAgent agent : agents) {
            agentMap.put(agent.agentName(), agent);
        }
    }

    /**
     * Get all registered agents.
     */
    public List<ResourceGenAgent> getAllAgents() {
        return List.copyOf(agentMap.values());
    }

    /**
     * Get an agent by name.
     */
    public ResourceGenAgent getAgent(String agentName) {
        return agentMap.get(agentName);
    }

    /**
     * Total registered agents.
     */
    public int size() {
        return agentMap.size();
    }
}

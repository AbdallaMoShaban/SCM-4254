package com.scm.serviceb.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scm.serviceb.model.CourseCapacity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class AssignmentConfigLoader {

    @Value("${assignment.config-path}")
    private String configPath;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public Map<String, CourseCapacity> loadInitialCapacities() throws IOException {
        File file = new File(configPath);
        JsonNode root = objectMapper.readTree(file);
        JsonNode resourcesNode = root.path("resources");

        Map<String, CourseCapacity> map = new LinkedHashMap<>();
        for (JsonNode node : resourcesNode) {
            String id = node.path("resourceId").asText();
            String name = node.path("name").asText();
            int capacity = node.path("initialCapacity").asInt();
            map.put(id, new CourseCapacity(id, name, capacity));
        }
        return map;
    }
}
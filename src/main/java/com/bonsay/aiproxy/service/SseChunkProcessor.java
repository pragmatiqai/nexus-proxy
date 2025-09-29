package com.bonsay.aiproxy.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
@Slf4j
public class SseChunkProcessor {

    private static final Pattern CONTENT_PATH_PATTERN = Pattern.compile(".*/message/content/parts/\\d+$");

    private final ObjectMapper objectMapper = new ObjectMapper();


    public String parseMessage(String sseText) {
        List<String> messageParts = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new StringReader(sseText))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.startsWith("data:")) continue;

                String jsonPayload = line.substring(5).trim();
                if (jsonPayload.isEmpty() || jsonPayload.equals("[DONE]")) continue;

                JsonNode root = objectMapper.readTree(jsonPayload);

                if (root.has("v") && root.get("v").isTextual()) {
                    messageParts.add(root.get("v").asText());
                    continue;
                }

                JsonNode partsNode = root.path("v").path("message").path("content").path("parts");
                if (partsNode.isArray()) {
                    for (JsonNode part : partsNode) {
                        if (part.isTextual()) {
                            messageParts.add(part.asText());
                        }
                    }
                }

                if (root.has("o") && root.get("o").asText().equals("patch") && root.path("v").isArray()) {
                    for (JsonNode patch : root.path("v")) {
                        JsonNode pathNode = patch.path("p");
                        JsonNode valueNode = patch.path("v");

                        if (pathNode.isTextual() && valueNode.isTextual()) {
                            String path = pathNode.asText();
                            if (CONTENT_PATH_PATTERN.matcher(path).matches()) {
                                messageParts.add(valueNode.asText());
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse SSE message", e);
        }

        return String.join("", messageParts).trim();
    }
}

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

    public ConversationTurn parseMessage(String sseText) {
        List<String> userParts = new ArrayList<>();
        List<String> assistantParts = new ArrayList<>();
        String currentRole = "";

        try (BufferedReader reader = new BufferedReader(new StringReader(sseText))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.startsWith("data:")) continue;

                String jsonPayload = line.substring(5).trim();
                if (jsonPayload.isEmpty() || jsonPayload.equals("[DONE]")) continue;

                JsonNode root = objectMapper.readTree(jsonPayload);

                // --- Handle input_message (user request) ---
                if ("input_message".equals(root.path("type").asText())) {
                    String role = root.path("input_message").path("author").path("role").asText("");
                    currentRole = role;
                    if ("user".equals(role)) {
                        JsonNode partsNode = root.path("input_message").path("content").path("parts");
                        if (partsNode.isArray()) {
                            for (JsonNode part : partsNode) {
                                if (part.isTextual()) {
                                    userParts.add(part.asText());
                                }
                            }
                        }
                    }
                    continue;
                }

                // --- Handle full assistant message objects ---
                JsonNode messageNode = root.path("v").path("message");
                if (!messageNode.isMissingNode()) {
                    JsonNode roleNode = messageNode.path("author").path("role");
                    if (roleNode.isTextual()) {
                        currentRole = roleNode.asText();
                    }

                    if ("assistant".equals(currentRole)) {
                        JsonNode partsNode = messageNode.path("content").path("parts");
                        if (partsNode.isArray()) {
                            for (JsonNode part : partsNode) {
                                if (part.isTextual()) {
                                    assistantParts.add(part.asText());
                                }
                            }
                        }
                    }
                }

                // --- Handle patch events with top-level "o":"patch" ---
                if (root.has("o") && "patch".equals(root.get("o").asText()) && root.path("v").isArray()) {
                    if ("assistant".equals(currentRole)) {
                        for (JsonNode patch : root.path("v")) {
                            collectPatch(assistantParts, patch);
                        }
                    }
                }

                // --- Handle array of patches without top-level "o":"patch" ---
                else if (root.has("v") && root.get("v").isArray() && !root.has("o")) {
                    if ("assistant".equals(currentRole)) {
                        for (JsonNode patch : root.get("v")) {
                            collectPatch(assistantParts, patch);
                        }
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse SSE message", e);
        }

        return new ConversationTurn(
                String.join("", userParts).trim(),
                String.join("", assistantParts).trim()
        );
    }

    private void collectPatch(List<String> parts, JsonNode patch) {
        JsonNode pathNode = patch.path("p");
        JsonNode valueNode = patch.path("v");

        if (pathNode.isTextual() && valueNode.isTextual()) {
            String path = pathNode.asText();
            if (CONTENT_PATH_PATTERN.matcher(path).matches()) {
                parts.add(valueNode.asText());
            }
        }
    }

    public record ConversationTurn(String userMessage, String assistantMessage) {

        @Override
        public String toString() {
            return "User: " + userMessage + "\nAssistant: " + assistantMessage;
        }
    }
}

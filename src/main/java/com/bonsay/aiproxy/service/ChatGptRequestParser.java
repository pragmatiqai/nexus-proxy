package com.bonsay.aiproxy.service;

import com.bonsay.aiproxy.domain.dto.ChatGptRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ChatGptRequestParser {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public String parseJson(String json) throws Exception {
        ChatGptRequest request = objectMapper.readValue(json, ChatGptRequest.class);

        for (var message : request.getMessages()) {
            List<String> parts = message.getContent().getParts();
            if (parts != null && !parts.isEmpty()) {
                return parts.getFirst();
            }
        }
        return StringUtils.EMPTY;
    }
}

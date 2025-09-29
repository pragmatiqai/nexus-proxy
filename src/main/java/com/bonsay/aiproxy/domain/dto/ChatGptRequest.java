package com.bonsay.aiproxy.domain.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ChatGptRequest {
    private List<Message> messages;

    @JsonIgnoreProperties(ignoreUnknown = true)
    @Data
    public static class Message {
        private Content content;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @Data
    public static class Content {
        private List<String> parts;
    }
}
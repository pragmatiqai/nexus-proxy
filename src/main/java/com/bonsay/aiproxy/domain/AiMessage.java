package com.bonsay.aiproxy.domain;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;

@Document(indexName = "ai-proxy-message")
@Getter
@Setter
@Builder
@ToString
public class AiMessage {
    @Id
    private String id;

    private String requestId;
    private String rawResponse;
    private String clientIp;
    private String userQuestion;
    private String parsedResponse;
    private String requestTime;
    private String username;
}

package com.bonsay.aiproxy.repository;

import com.bonsay.aiproxy.domain.AiMessage;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface AiMessageRepository extends ElasticsearchRepository<AiMessage, String> {
}

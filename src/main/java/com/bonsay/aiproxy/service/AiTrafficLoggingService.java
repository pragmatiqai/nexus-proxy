package com.bonsay.aiproxy.service;

import com.bonsay.aiproxy.domain.AiMessage;
import com.bonsay.aiproxy.repository.AiMessageRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

@Service
@Slf4j
public class AiTrafficLoggingService {

    private final ExecutorService executorService;
    private final AiMessageRepository repository;

    public AiTrafficLoggingService(@Qualifier("vtExecutor") ExecutorService executorService,
                                   AiMessageRepository repository) {
        this.executorService = executorService;
        this.repository = repository;
    }

    public void logMessage(AiMessage message) {
        log.debug("Saving message: {}", message);
        repository.save(message);
    }

    public void logMessageAsync(AiMessage message) {
        CompletableFuture.runAsync(() -> logMessage(message), executorService);
    }
}

package com.bonsay.aiproxy;

import com.bonsay.aiproxy.repository.AiMessageRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import static org.mockito.Mockito.mock;

@SpringBootTest
@Import(AiProxyApplicationTests.NoElasticRepositoryConfig.class)
class AiProxyApplicationTests {

    @Test
    void contextLoads() {
    }

    @TestConfiguration
    public static class NoElasticRepositoryConfig {
        @Bean
        public AiMessageRepository aiMessageRepository() {
            return mock(AiMessageRepository.class);
        }
    }

}

package com.bonsay.aiproxy.service;

import com.bonsay.aiproxy.filter.AiTrafficLoggingFilter;
import com.bonsay.aiproxy.security.AuthFilter;
import io.netty.handler.codec.http.HttpMethod;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.littleshoot.proxy.ChainedProxyAdapter;
import org.littleshoot.proxy.HttpProxyServer;
import org.littleshoot.proxy.impl.DefaultHttpProxyServer;
import org.littleshoot.proxy.mitm.CertificateSniffingMitmManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetSocketAddress;

@Component
@Slf4j
@RequiredArgsConstructor
public class ProxyServer {

    public static final String CHATGPT_DOMAIN = "chatgpt.com";

    @Value("${proxy.port:8081}")
    private int proxyPort;

    @Value("${proxy.upstream.port:8082}")
    private int upstreamProxyPort;

    private final AiTrafficLoggingService loggingService;
    private final SseChunkProcessor sseChunkProcessor;
    private final ChatGptRequestParser chatGptRequestParser;

    private HttpProxyServer directConnectionServer;
    private HttpProxyServer aiHandlingServer;

    @PostConstruct
    public void start() {
        try {
            directConnectionServer = DefaultHttpProxyServer.bootstrap()
                    .withPort(proxyPort)
                    .withAddress(new InetSocketAddress("0.0.0.0", proxyPort))
                    .withChainProxyManager((httpRequest, queue) -> {
                        boolean isConnect = httpRequest.method() == HttpMethod.CONNECT;
                        if (httpRequest.uri().contains(CHATGPT_DOMAIN)) {
                            queue.add(new ChainedProxyAdapter() {
                                @Override
                                public InetSocketAddress getChainedProxyAddress() {
                                    return new InetSocketAddress("127.0.0.1", upstreamProxyPort); // Replace with actual upstream proxy
                                }
                            });
                            if (log.isDebugEnabled()) {
                                log.debug("[CHAIN PROXY] Routing to AI Handling Proxy for URI: {}, isConnect: {}", httpRequest.uri(), isConnect);
                            }
                        } else {
                            if (log.isDebugEnabled()) {
                                log.debug("[DIRECT] Direct connection for URI: {}, isConnect: {}", httpRequest.uri(), isConnect);
                            }
                            queue.add(ChainedProxyAdapter.FALLBACK_TO_DIRECT_CONNECTION);
                        }
                    })
                    .withManInTheMiddle(new CertificateSniffingMitmManager())
                    .withFiltersSource(new AuthFilter())
                    .start();

            aiHandlingServer = DefaultHttpProxyServer.bootstrap()
                    .withPort(upstreamProxyPort)
                    .withManInTheMiddle(new CertificateSniffingMitmManager())
                    .withFiltersSource(new AiTrafficLoggingFilter(loggingService, sseChunkProcessor, chatGptRequestParser))
                    .start();

            log.info("Proxy server started on port {} with upstream AI handling on port {}", proxyPort, upstreamProxyPort);

        } catch (Exception e) {
            log.error("Failed to start proxy server", e);
        }
    }

    @PreDestroy
    public void stop() {
        if (directConnectionServer != null) {
            directConnectionServer.stop();
            log.info("Proxy server stopped");
        }

        if (aiHandlingServer != null) {
            aiHandlingServer.stop();
            log.info("AI Handling Proxy server stopped");
        }
    }

}

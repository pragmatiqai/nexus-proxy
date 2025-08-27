package com.bonsay.aiproxy.service;

import com.bonsay.aiproxy.filter.AiTrafficLoggingFilter;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.littleshoot.proxy.HttpProxyServer;
import org.littleshoot.proxy.impl.DefaultHttpProxyServer;
import org.littleshoot.proxy.mitm.CertificateSniffingMitmManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class ProxyServer {

    @Value("${proxy.port:8081}")
    private int proxyPort;

    private final AiTrafficLoggingService loggingService;

    private HttpProxyServer server;

    @PostConstruct
    public void start() {
        try {
            server = DefaultHttpProxyServer.bootstrap()
                    .withPort(proxyPort)
                    .withManInTheMiddle(new CertificateSniffingMitmManager())
//                    .withChainProxyManager(new ChainedProxyManager() {
//                        @Override
//                        public void lookupChainedProxies(HttpRequest httpRequest, Queue<ChainedProxy> queue) {
//                            queue.add(new ChainedProxyAdapter() {
//                                @Override
//                                public InetSocketAddress getChainedProxyAddress() {
//                                    return new InetSocketAddress("127.0.0.1", 8080); // Replace with actual upstream proxy
//                                }
//
//                                @Override
//                                public SSLEngine newSslEngine() {
//                                    return null;
//                                }
//                            });
//                        }
//                    })
                    .withFiltersSource(new AiTrafficLoggingFilter(loggingService))
                    .start();
            log.info("Proxy server started on port: {}", proxyPort);

        } catch (Exception e) {
            log.error("Failed to start proxy server on port {}: {}", proxyPort, e.getMessage(), e);
        }
    }

    @PreDestroy
    public void stop() {
        if (server != null) {
            server.stop();
            log.info("Proxy server stopped");
        }
    }

}

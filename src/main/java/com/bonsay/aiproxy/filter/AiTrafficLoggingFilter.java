package com.bonsay.aiproxy.filter;

import com.bonsay.aiproxy.domain.AiMessage;
import com.bonsay.aiproxy.service.AiTrafficLoggingService;
import com.bonsay.aiproxy.service.ChatGptRequestParser;
import com.bonsay.aiproxy.service.SseChunkProcessor;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http.*;
import io.netty.util.CharsetUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.littleshoot.proxy.HttpFilters;
import org.littleshoot.proxy.HttpFiltersAdapter;
import org.littleshoot.proxy.HttpFiltersSourceAdapter;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.Consumer;

@Slf4j
public class AiTrafficLoggingFilter extends HttpFiltersSourceAdapter {

    private final AiTrafficLoggingService loggingService;
    private final SseChunkProcessor sseChunkProcessor;
    private final ChatGptRequestParser chatGptRequestParser;


    public AiTrafficLoggingFilter(AiTrafficLoggingService loggingService,
                                  SseChunkProcessor sseChunkProcessor,
                                  ChatGptRequestParser chatGptRequestParser) {
        this.loggingService = loggingService;
        this.sseChunkProcessor = sseChunkProcessor;
        this.chatGptRequestParser = chatGptRequestParser;
    }

    @Override
    public HttpFilters filterRequest(HttpRequest originalRequest, ChannelHandlerContext ctx) {
        if (originalRequest.method() == HttpMethod.POST) {
            AiTrafficFilter aiTrafficFilter = new AiTrafficFilter(originalRequest, ctx);
            return new TimingFilters(originalRequest, ctx, aiTrafficFilter);
        } else {
            return super.filterRequest(originalRequest, ctx);
        }
    }

    public class AiTrafficFilter extends HttpFiltersAdapter implements TrafficFilters {

        private final String requestId;
        private final StringBuilder responseBuffer = new StringBuilder();
        private final StringBuilder requestBuffer = new StringBuilder();
        private final LocalDateTime requestStartTime;

        // is Server-Sent Events response
        private boolean isSSEResponse = false;
        private String clientIp;
        private String rawRequestBody;
        private String authUser;

        public AiTrafficFilter(HttpRequest originalRequest, ChannelHandlerContext ctx) {
            super(originalRequest, ctx);
            this.requestId = originalRequest.uri() + "_" + System.currentTimeMillis();
            this.requestStartTime = LocalDateTime.now();

            if (ctx != null && ctx.channel().remoteAddress() instanceof InetSocketAddress remote) {
                this.clientIp = remote.getAddress().getHostAddress();
            }
        }

        @Override
        public HttpObject serverToProxyResponse(HttpObject httpObject) {
            if (httpObject instanceof HttpResponse response) {
                String contentType = response.headers().get(HttpHeaderNames.CONTENT_TYPE);

                if (contentType != null && contentType.contains("text/event-stream")) {
                    if (log.isDebugEnabled()) {
                        log.debug("Detected SSE response for request ID: {}", requestId);
                    }
                    isSSEResponse = true;
                }

            }

            if (isSSEResponse && httpObject instanceof HttpContent content) {
                ByteBuf buf = content.content();

                if (buf.readableBytes() > 0) {
                    String chunk = buf.toString(StandardCharsets.UTF_8);
                    if (log.isDebugEnabled()) {
                        log.debug("Received SSE chunk for request ID {}: {}", requestId, chunk);
                    }
                    responseBuffer.append(chunk);
                }

                if (content instanceof LastHttpContent) {
                    // Log the complete SSE response
                    if (log.isDebugEnabled()) {
                        log.debug("End of SSE stream for request ID: {}", requestId);
                    }
                    if (!responseBuffer.isEmpty()) {
                        String userQuestion = null;
                        try {
                            userQuestion = chatGptRequestParser.parseJson(rawRequestBody);
                        } catch (Exception e) {
                            log.error("Failed to parse user question from request body for request ID {}: {}", requestId, e.getMessage());
                        }

                        SseChunkProcessor.ConversationTurn parsedResponse = sseChunkProcessor.parseMessage(responseBuffer.toString());

                        loggingService.logMessageAsync(
                                AiMessage.builder()
                                        .requestId(requestId)
                                        .requestTime(requestStartTime.toString())
                                        .clientIp(clientIp)
                                        .userQuestion(userQuestion)
                                        .rawResponse(responseBuffer.toString())
                                        .parsedResponse(parsedResponse.assistantMessage())
                                        .username(authUser)
                                        .build()
                        );
                    }
                    responseBuffer.setLength(0); // Clear the buffer
                    // End of SSE stream
                }
            }

            return httpObject;
        }

        @Override
        public HttpObject serverToProxyResponse(HttpObject httpObject, Consumer<String> completeResponseCb) {
            HttpObject result = serverToProxyResponse(httpObject);
            if (isSSEResponse && httpObject instanceof LastHttpContent) {
                completeResponseCb.accept(requestId);
            }
            return result;
        }

        @Override
        public HttpResponse proxyToServerRequest(HttpObject httpObject) {
            if (httpObject instanceof HttpContent content) {
                ByteBuf buf = content.content();
                requestBuffer.append(buf.toString(CharsetUtil.UTF_8));

                if (content instanceof LastHttpContent) {
                    rawRequestBody = requestBuffer.toString();
                    requestBuffer.setLength(0);
                }
            }

            return null;
        }

        @Override
        public HttpResponse clientToProxyRequest(HttpObject httpObject) {
            if (httpObject instanceof HttpRequest request) {
                if (clientIp == null) {
                    clientIp = request.headers().get("X-Forwarded-For");
                    if (clientIp == null || clientIp.isEmpty()) {
                        clientIp = request.headers().get("X-Real-IP");
                    }
                }

                Optional.ofNullable(request.headers().get("X-Authenticated-User"))
                        .filter(StringUtils::isNotBlank)
                        .ifPresent(v -> authUser = v);
            }
            return null;
        }
    }
}

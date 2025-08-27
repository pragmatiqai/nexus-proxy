package com.bonsay.aiproxy.filter;

import com.bonsay.aiproxy.domain.AiMessage;
import com.bonsay.aiproxy.service.AiTrafficLoggingService;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http.*;
import lombok.extern.slf4j.Slf4j;
import org.littleshoot.proxy.HttpFilters;
import org.littleshoot.proxy.HttpFiltersAdapter;
import org.littleshoot.proxy.HttpFiltersSourceAdapter;

import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

@Slf4j
public class AiTrafficLoggingFilter extends HttpFiltersSourceAdapter {

    public static final String CHATGPT = "chatgpt";
    private final AiTrafficLoggingService loggingService;


    public AiTrafficLoggingFilter(AiTrafficLoggingService loggingService) {
        this.loggingService = loggingService;
    }

    @Override
    public HttpFilters filterRequest(HttpRequest originalRequest, ChannelHandlerContext ctx) {
        String host = originalRequest.headers().get("Host");
        boolean isPost = originalRequest.method().equals(HttpMethod.POST);
        if (host != null && host.contains(CHATGPT) && isPost) {
            AiTrafficFilter aiTrafficFilter = new AiTrafficFilter(originalRequest, ctx);
            return new TimingFilters(originalRequest, ctx, aiTrafficFilter);
        } else {
            return super.filterRequest(originalRequest, ctx);
        }
    }

    public class AiTrafficFilter extends HttpFiltersAdapter implements TrafficFilters {

        private final String requestId;
        private final StringBuilder responseBuffer = new StringBuilder();
        // is Server-Sent Events response
        private boolean isSSEResponse = false;

        public AiTrafficFilter(HttpRequest originalRequest, ChannelHandlerContext ctx) {
            super(originalRequest, ctx);
            this.requestId = originalRequest.uri() + "_" + System.currentTimeMillis();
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
                        loggingService.logMessageAsync(
                                AiMessage.builder()
                                        .requestId(requestId)
                                        .rawResponse(responseBuffer.toString())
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
    }
}

package com.bonsay.aiproxy.proxy.filter;

import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http.HttpObject;
import io.netty.handler.codec.http.HttpRequest;
import io.netty.handler.codec.http.HttpResponse;
import lombok.extern.slf4j.Slf4j;
import org.littleshoot.proxy.HttpFiltersAdapter;

@Slf4j
public class TimingFilters extends HttpFiltersAdapter {
    private final TrafficFilters delegate;
    private final long startTime;

    public TimingFilters(HttpRequest originalRequest, ChannelHandlerContext ctx, TrafficFilters delegate) {
        super(originalRequest, ctx);
        this.delegate = delegate;
        this.startTime = System.nanoTime();
    }

    @Override
    public HttpObject serverToProxyResponse(HttpObject httpObject) {
        return delegate.serverToProxyResponse(httpObject, reqId -> {
            long duration = System.nanoTime() - startTime;
            log.info("Request {} took {} ms", reqId, duration / 1_000_000);
        });
    }

    // forward other methods to delegate...
    @Override
    public HttpResponse clientToProxyRequest(HttpObject httpObject) {
        return delegate.clientToProxyRequest(httpObject);
    }

    @Override
    public HttpResponse proxyToServerRequest(HttpObject httpObject) {
        return delegate.proxyToServerRequest(httpObject);
    }

    @Override
    public HttpObject proxyToClientResponse(HttpObject httpObject) {
        return delegate.proxyToClientResponse(httpObject);
    }
}


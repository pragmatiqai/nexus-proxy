package com.bonsay.aiproxy.proxy.filter;

import io.netty.handler.codec.http.HttpObject;
import org.littleshoot.proxy.HttpFilters;

import java.util.function.Consumer;

public interface TrafficFilters extends HttpFilters {
    HttpObject serverToProxyResponse(HttpObject httpObject, Consumer<String> completeResponseCallback);
}

package com.bonsay.aiproxy.security;

import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.handler.codec.http.*;
import io.netty.util.AttributeKey;
import io.netty.util.CharsetUtil;
import org.littleshoot.proxy.HttpFilters;
import org.littleshoot.proxy.HttpFiltersAdapter;
import org.littleshoot.proxy.HttpFiltersSourceAdapter;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.Map;

public class AuthFilter extends HttpFiltersSourceAdapter {

    private static final Map<String, String> validUsers = Map.of(
            "user", "pass", // username: user, password: pass
            "admin", "secret" // username: admin, password: secret
    );

    private static final AttributeKey<String> USERNAME_KEY = AttributeKey.valueOf("AUTH_USER");
    public static final String PROXY_REALM = "MyProxyRealm";

    @Override
    public HttpFilters filterRequest(HttpRequest originalRequest, ChannelHandlerContext ctx) {

        setupAuthCleanupHandler(ctx);
        setupProxyAuthHeaderReinjectHandler(ctx);

        return new HttpFiltersAdapter(originalRequest, ctx) {

            @Override
            public HttpResponse clientToProxyRequest(HttpObject httpObject) {
                if (!(httpObject instanceof HttpRequest req)) {
                    return null;
                }

                // if we already authenticated on this connection, inject header & continue
                String knownUser = ctx.channel().attr(USERNAME_KEY).get();
                if (knownUser != null) {
                    req.headers().set("X-Authenticated-User", knownUser);
                    req.headers().remove(HttpHeaderNames.PROXY_AUTHORIZATION); // don't forward
                    return null;
                }

                // check Proxy-Authorization header (Basic)
                String proxyAuth = req.headers().get(HttpHeaderNames.PROXY_AUTHORIZATION);
                if (proxyAuth == null) {
                    return proxyAuthRequired();
                }
                if (!proxyAuth.startsWith("Basic ")) {
                    return proxyAuthRequired();
                }

                String b64 = proxyAuth.substring(6).trim();
                final String userPass;
                try {
                    userPass = new String(Base64.getDecoder().decode(b64), StandardCharsets.UTF_8);
                } catch (IllegalArgumentException e) {
                    return proxyAuthRequired();
                }

                int idx = userPass.indexOf(':');
                if (idx <= 0) {
                    return proxyAuthRequired();
                }
                String user = userPass.substring(0, idx);
                String pass = userPass.substring(idx + 1);

                if (!checkUser(user, pass)) {
                    return proxyAuthRequired();
                }

                // success: store user on channel and inject header
                ctx.channel().attr(USERNAME_KEY).set(user);
                req.headers().set("X-Authenticated-User", user);
                req.headers().remove(HttpHeaderNames.PROXY_AUTHORIZATION); // do not forward credentials
                return null;
            }
        };
    }

    private static void setupProxyAuthHeaderReinjectHandler(ChannelHandlerContext ctx) {
        if (ctx.pipeline().get("force-proxy-auth") == null) {
            ctx.pipeline().addLast("force-proxy-auth",
                    new ChannelOutboundHandlerAdapter() {
                        @Override
                        public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
                            if (msg instanceof HttpResponse resp && resp.status().code() == 407) {
                                // re-inject Proxy-Authenticate header here
                                resp.headers().set(
                                        HttpHeaderNames.PROXY_AUTHENTICATE,
                                        "Basic realm=\"" + PROXY_REALM + "\""
                                );
                            }

                            super.write(ctx, msg, promise);
                        }
                    });
        }
    }

    private static void setupAuthCleanupHandler(ChannelHandlerContext ctx) {
        // install a one-time cleanup handler per channel to clear the attribute on close
        if (ctx.pipeline().get("auth-cleaner") == null) {
            ctx.pipeline().addLast("auth-cleaner", new ChannelInboundHandlerAdapter() {
                @Override
                public void channelInactive(ChannelHandlerContext ctx) throws Exception {
                    ctx.channel().attr(USERNAME_KEY).set(null);
                    super.channelInactive(ctx);
                }
            });
        }
    }


    private static boolean checkUser(String user, String pass) {
        return validUsers.containsKey(user) && validUsers.get(user).equals(pass);
    }

    private static HttpResponse proxyAuthRequired() {
        String body = """
                <!DOCTYPE HTML "-//IETF//DTD HTML 2.0//EN">
                <html>
                    <head>
                        <title>407 Proxy Authentication Required</title>
                    </head>
                    <body>
                        <h1>Proxy Authentication Required</h1>
                        <p>This server could not verify that you
                        are authorized to access the document
                        requested.  Either you supplied the wrong
                        credentials (e.g., bad password), or your
                        browser doesn't understand how to supply
                        the credentials required.</p>
                    </body>
                </html>
                """;

        DefaultFullHttpResponse resp = new DefaultFullHttpResponse(
                HttpVersion.HTTP_1_1,
                HttpResponseStatus.PROXY_AUTHENTICATION_REQUIRED,
                Unpooled.copiedBuffer(body, CharsetUtil.UTF_8));
        resp.headers().set(HttpHeaderNames.PROXY_AUTHENTICATE, "Basic realm=\"" + PROXY_REALM + "\"");
        resp.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, body.length());
        resp.headers().set(HttpHeaderNames.CONTENT_TYPE, "text/html; charset=UTF-8");
        HttpHeaders.setDate(resp, new Date());
        return resp;
    }
}

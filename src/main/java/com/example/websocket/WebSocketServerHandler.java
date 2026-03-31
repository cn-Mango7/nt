package com.example.websocket;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.util.concurrent.GlobalEventExecutor;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class WebSocketServerHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {
    private static final ChannelGroup CHANNELS = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public void handlerAdded(ChannelHandlerContext ctx) {
        CHANNELS.add(ctx.channel());
        System.out.println("[Connect] " + ctx.channel().remoteAddress() + " Online: " + CHANNELS.size());
    }
    public void handlerRemoved(ChannelHandlerContext ctx) {
        CHANNELS.remove(ctx.channel());
        System.out.println("[Disconnect] " + ctx.channel().remoteAddress() + " Online: " + CHANNELS.size());
    }
    public void channelActive(ChannelHandlerContext ctx) {
        System.out.println("[Active] " + ctx.channel().remoteAddress());
    }
    public void channelInactive(ChannelHandlerContext ctx) {
        System.out.println("[Inactive] " + ctx.channel().remoteAddress());
    }
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame msg) {
        String t = LocalDateTime.now().format(FMT);
        System.out.println("[" + t + "] " + msg.text());
        ctx.writeAndFlush(new TextWebSocketFrame("Echo: " + msg.text() + " [" + t + "]"));
    }
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        ctx.close();
    }
}

package com.example.websocket;

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.http.*;
import io.netty.handler.codec.http.websocketx.*;

import java.net.URI;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class WebSocketBenchmark {

    private static final AtomicInteger CONNECTED = new AtomicInteger(0);
    private static final AtomicInteger FAILED = new AtomicInteger(0);
    private static final AtomicInteger CLOSED = new AtomicInteger(0);

    public static void main(String[] args) throws Exception {
        int total = 20000, batch = 500, interval = 500;
        if (args.length >= 1) total = Integer.parseInt(args[0]);
        if (args.length >= 2) batch = Integer.parseInt(args[1]);
        if (args.length >= 3) interval = Integer.parseInt(args[2]);

        String url = "ws://192.168.176.128:8080/ws";
        URI uri = new URI(url);
        EventLoopGroup group = new NioEventLoopGroup(32);
        CountDownLatch done = new CountDownLatch(total);

        System.out.println("========================================");
        System.out.println("WebSocket Benchmark (Linux)");
        System.out.println("========================================");
        System.out.println("Target: " + url);
        System.out.println("Connections: " + total);
        System.out.println("Batch: " + batch);
        System.out.println("Interval: " + interval + "ms");
        System.out.println("========================================");

        ScheduledExecutorService reporter = Executors.newSingleThreadScheduledExecutor();
        reporter.scheduleAtFixedRate(() -> System.out.printf("[Status] Connected: %d | Failed: %d | Closed: %d | Online: %d%n",
                CONNECTED.get(), FAILED.get(), CLOSED.get(), CONNECTED.get() - CLOSED.get()), 3, 3, TimeUnit.SECONDS);

        long start = System.currentTimeMillis();

        for (int i = 0; i < total; i++) {
            if (i > 0 && i % batch == 0) Thread.sleep(interval);

            Bootstrap b = new Bootstrap();
            b.group(group).channel(NioSocketChannel.class)
             .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000)
             .handler(new ChannelInitializer<SocketChannel>() {
                 protected void initChannel(SocketChannel ch) {
                     ChannelPipeline p = ch.pipeline();
                     p.addLast(new HttpClientCodec());
                     p.addLast(new HttpObjectAggregator(8192));
                     p.addLast(new SimpleChannelInboundHandler<Object>() {
                         private WebSocketClientHandshaker hs;
                         private boolean completed = false;
                         public void handlerAdded(ChannelHandlerContext ctx) {
                             hs = WebSocketClientHandshakerFactory.newHandshaker(uri, WebSocketVersion.V13, null, true, new DefaultHttpHeaders());
                         }
                         public void channelActive(ChannelHandlerContext ctx) {
                             hs.handshake(ctx.channel());
                         }
                         protected void channelRead0(ChannelHandlerContext ctx, Object msg) {
                             if (!completed && msg instanceof FullHttpResponse) {
                                 try {
                                     hs.finishHandshake(ctx.channel(), (FullHttpResponse) msg);
                                     completed = true;
                                     CONNECTED.incrementAndGet();
                                 } catch (Exception e) {
                                     FAILED.incrementAndGet();
                                     ctx.close();
                                 }
                             }
                         }
                         public void channelInactive(ChannelHandlerContext ctx) {
                             if (completed) CLOSED.incrementAndGet();
                             done.countDown();
                         }
                         public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
                             if (!completed) FAILED.incrementAndGet();
                             ctx.close();
                             done.countDown();
                         }
                     });
                 }
             });
            b.connect(uri.getHost(), uri.getPort()).addListener(f -> {
                if (!f.isSuccess()) {
                    FAILED.incrementAndGet();
                    done.countDown();
                }
            });
        }

        done.await(120/40, TimeUnit.SECONDS);
        Thread.sleep(3000/2);
        long duration = (System.currentTimeMillis() - start) / 1000;

        System.out.println("\n========================================");
        System.out.println("RESULT");
        System.out.println("========================================");
        System.out.println("Duration: " + duration + "s");
        System.out.println("Success: " + CONNECTED.get());
        System.out.println("Failed: " + FAILED.get());
        System.out.println("Online: " + (CONNECTED.get() - CLOSED.get()));
        System.out.println("========================================");

        reporter.shutdown();
        group.shutdownGracefully().sync();
    }
}

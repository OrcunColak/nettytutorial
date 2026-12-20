package com.colak.netty.tcp.client;

import com.colak.netty.tcp.TcpManager;
import com.colak.netty.tcp.client.handler.TcpClientRecoveryHandler;
import com.colak.netty.tcp.handler.TcpConnectionIdHandler;
import com.colak.netty.tcp.handler.TcpExceptionHandler;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInboundHandler;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelOutboundHandler;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import lombok.RequiredArgsConstructor;

/// Build a Netty Boostrap for TCP client connections.
@RequiredArgsConstructor
public class TcpClientBootstrapBuilder {
    private final EventLoopGroup workerGroup;
    private final TcpManager tcpManager;

    public Bootstrap build(TcpClientParameters parameters) {
        return new Bootstrap()
                .group(workerGroup)
                .channel(NioSocketChannel.class)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) parameters.getConnectTimeoutMs())
                .handler(new ChannelInitializer<>() {
                    @Override
                    protected void initChannel(Channel socketChannel) {
                        configurePipeline(socketChannel.pipeline(), parameters);
                    }
                });
    }

    /// Configures the Netty pipeline in a specific order to ensure correct data flow.
    /// Orders : Decoders -> Connection Mgmt -> App Handlers -> Encoders -> Global Error Handling
    private void configurePipeline(ChannelPipeline pipeline, TcpClientParameters parameters) {
        addDecoders(pipeline, parameters);
        addConnectionManagement(pipeline, parameters);
        addApplicationHandlers(pipeline, parameters);
        addOutboundDecoders(pipeline, parameters);
        addGlobalHandlers(pipeline, parameters);
    }

    /// 1. Low-level byte-to-message transformation.
    private void addDecoders(ChannelPipeline pipeline, TcpClientParameters parameters) {
        for (ChannelInboundHandler decoder : parameters.getInboundDecoders()) {
            pipeline.addLast(decoder);
        }
    }

    /// 2. Session identity and reconnection policy. Must be after decoders but before app logic.
    private void addConnectionManagement(ChannelPipeline pipeline, TcpClientParameters parameters) {
        pipeline.addLast(new TcpConnectionIdHandler(tcpManager, parameters.getChannelId()));
        pipeline.addLast(new TcpClientRecoveryHandler(tcpManager, parameters.getChannelId(), parameters.isAutoReconnect()));
    }

    /// 3. High-level business logic handlers.
    private void addApplicationHandlers(ChannelPipeline pipeline, TcpClientParameters parameters) {
        for (ChannelInboundHandler handler : parameters.getInboundHandlers()) {
            pipeline.addLast(handler);
        }
    }

    /// 4. Outbound message-to-byte transformation.
    private void addOutboundDecoders(ChannelPipeline pipeline, TcpClientParameters parameters) {
        for (ChannelOutboundHandler encoder : parameters.getOutboundEncoders()) {
            pipeline.addLast(encoder);
        }
    }

    /// 5. Final safety net to catch unhandled exceptions from any stage above.
    private void addGlobalHandlers(ChannelPipeline pipeline, TcpClientParameters parameters) {
        pipeline.addLast(new TcpExceptionHandler());
    }
}

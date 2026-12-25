package com.colak.netty.udp.client;

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.socket.nio.NioDatagramChannel;
import lombok.RequiredArgsConstructor;

/// Builds a Netty Bootstrap for UDP client connections.
@RequiredArgsConstructor
public class UdpClientBootstrapBuilder {
    private final EventLoopGroup workerGroup;

    public Bootstrap build(UdpClientParameters parameters) {
        Bootstrap bootstrap = new Bootstrap();
        bootstrap.group(workerGroup)
                .channel(NioDatagramChannel.class)
                .handler(new ChannelInitializer<NioDatagramChannel>() {
                    @Override
                    protected void initChannel(NioDatagramChannel channel) {
                        configurePipeline(channel.pipeline(), parameters);
                    }
                })
                // Enabled broadcast datagram sending; false is the socket default
                .option(ChannelOption.SO_BROADCAST, true);
        return bootstrap;
    }

    /// Configures the Netty pipeline. The pipeline stays empty when no inbound handler
    /// is provided, which is correct for write-only clients that ignore responses.
    private void configurePipeline(ChannelPipeline pipeline, UdpClientParameters parameters) {
        if (parameters.getInboundHandler() != null) {
            pipeline.addLast(parameters.getInboundHandler());
        }
    }
}

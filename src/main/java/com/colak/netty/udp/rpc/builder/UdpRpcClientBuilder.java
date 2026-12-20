package com.colak.netty.udp.rpc.builder;

import com.colak.netty.core.NettyManager;
import com.colak.netty.udp.rpc.RetryInterceptor;
import com.colak.netty.udp.rpc.UdpRpcClient;
import com.colak.netty.udp.rpc.handler.RpcResponseInboundHandler;
import com.colak.netty.core.rpc.managed.Managed;
import com.colak.netty.udp.rpc.response.CorrelationResponseRegistry;
import com.colak.netty.udp.rpc.response.CorrelationStrategy;
import com.colak.netty.udp.rpc.response.DefaultCorrelationStrategy;
import io.netty.channel.ChannelInboundHandler;
import io.netty.channel.ChannelOutboundHandler;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Getter
public class UdpRpcClientBuilder {
    /// Required fields
    private Managed<NettyManager> nettyResource;
    private String channelId;
    private Integer port;

    /// Optional fields with defaults
    private final List<ChannelInboundHandler> inboundDecoders = new ArrayList<>();
    private final List<ChannelInboundHandler> inboundHandlers = new ArrayList<>();
    private final List<ChannelOutboundHandler> outboundEncoders = new ArrayList<>();
    private final CorrelationResponseRegistry registry = new CorrelationResponseRegistry();
    private CorrelationStrategy correlationStrategy = new DefaultCorrelationStrategy();
    /// responseHandler will be created dynamically
    private RpcResponseInboundHandler rpcResponseHandler;
    private RetryInterceptor retryInterceptor = RetryInterceptor.NOOP;
    private int maxAttempts = 3;
    /// thread naming
    private String threadNamePrefix = "udp-rpc-client-";

    public UdpRpcClientBuilder() {
    }

    public UdpRpcClientBuilder nettyManager(NettyManager nettyManager) {
        this.nettyResource = Managed.shared(nettyManager);
        return this;
    }

    public UdpRpcClientBuilder channelId(String channelId) {
        this.channelId = channelId;
        return this;
    }

    public UdpRpcClientBuilder port(int port) {
        this.port = port;
        return this;
    }

    public UdpRpcClientBuilder addInboundDecoder(ChannelInboundHandler decoder) {
        this.inboundDecoders.add(decoder);
        return this;
    }

    public UdpRpcClientBuilder addInboundDecoders(List<ChannelInboundHandler> decoders) {
        this.inboundDecoders.addAll(decoders);
        return this;
    }

    public UdpRpcClientBuilder addInboundHandler(ChannelInboundHandler handler) {
        this.inboundHandlers.add(handler);
        return this;
    }

    public UdpRpcClientBuilder addInboundHandlers(List<ChannelInboundHandler> handlers) {
        this.inboundHandlers.addAll(handlers);
        return this;
    }

    public UdpRpcClientBuilder addOutboundEncoder(ChannelOutboundHandler encoder) {
        this.outboundEncoders.add(encoder);
        return this;
    }

    public UdpRpcClientBuilder addOutboundEncoders(List<ChannelOutboundHandler> encoders) {
        this.outboundEncoders.addAll(encoders);
        return this;
    }

    public UdpRpcClientBuilder correlationStrategy(CorrelationStrategy correlationStrategy) {
        Objects.requireNonNull(correlationStrategy, "correlationStrategy must be provided");
        this.correlationStrategy = correlationStrategy;
        return this;
    }

    public UdpRpcClientBuilder retryInterceptor(RetryInterceptor retryInterceptor) {
        this.retryInterceptor = retryInterceptor;
        return this;
    }

    public UdpRpcClientBuilder maxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
        return this;
    }

    public UdpRpcClientBuilder threadNamePrefix(String threadNamePrefix) {
        this.threadNamePrefix = threadNamePrefix;
        return this;
    }

    public UdpRpcClient build() {
        // Provide defaults where possible
        if (nettyResource == null) {
            NettyManager nettyManager = NettyManager.builder()
                    .workerThreads(1)
                    .threadNamePrefix(threadNamePrefix)
                    .build();
            nettyResource = Managed.owned(nettyManager, nettyManager::shutdown);
        }
        if (rpcResponseHandler == null) {
            rpcResponseHandler = new RpcResponseInboundHandler(registry, correlationStrategy);
        }
        // Validate required fields
        validateRequiredFields();
        return new UdpRpcClient(this);
    }

    private void validateRequiredFields() {
        if (channelId == null || channelId.isBlank()) {
            throw new IllegalArgumentException("channelId must be provided");
        }
        Objects.requireNonNull(port, "port must be provided");
        if (inboundDecoders.isEmpty()) {
            throw new IllegalArgumentException("inboundDecoders must be provided");
        }
    }
}
package com.colak.netty.tcp.client;

import io.netty.channel.ChannelInboundHandler;
import io.netty.channel.ChannelOutboundHandler;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TcpClientParametersBuilder {
    String channelId;
    String host;
    Integer port;
    final List<ChannelInboundHandler> inboundDecoders = new ArrayList<>();
    final List<ChannelInboundHandler> inboundHandlers = new ArrayList<>();
    final List<ChannelOutboundHandler> outboundEncoders = new ArrayList<>();
    int connectTimeoutMs = Math.toIntExact(Duration.ofSeconds(5).toMillis());
    boolean autoReconnect = false;
    Duration reconnectInitialBackoff = Duration.ofSeconds(1);
    Duration reconnectBackoffIncrements = Duration.ofSeconds(1);
    Duration reconnectMaxBackoff = Duration.ofSeconds(30);
    Integer reconnectMaxRetries = null;
    ConnectionStatusListener statusListener;

    TcpClientParametersBuilder() {
    }

    public TcpClientParametersBuilder channelId(String channelId) {
        this.channelId = channelId;
        return this;
    }

    public TcpClientParametersBuilder host(String host) {
        this.host = host;
        return this;
    }

    public TcpClientParametersBuilder port(int port) {
        this.port = port;
        return this;
    }

    public TcpClientParametersBuilder addInboundDecoder(ChannelInboundHandler handler) {
        this.inboundDecoders.add(handler);
        return this;
    }

    public TcpClientParametersBuilder addInboundDecoders(List<ChannelInboundHandler> handlers) {
        this.inboundDecoders.addAll(handlers);
        return this;
    }

    public TcpClientParametersBuilder addInboundHandler(ChannelInboundHandler handler) {
        this.inboundHandlers.add(handler);
        return this;
    }

    public TcpClientParametersBuilder addInboundHandlers(List<ChannelInboundHandler> handlers) {
        this.inboundHandlers.addAll(handlers);
        return this;
    }

    public TcpClientParametersBuilder addOutboundEncoder(ChannelOutboundHandler handler) {
        this.outboundEncoders.add(handler);
        return this;
    }

    public TcpClientParametersBuilder addOutboundEncoders(List<ChannelOutboundHandler> handlers) {
        this.outboundEncoders.addAll(handlers);
        return this;
    }

    public TcpClientParametersBuilder connectTimeoutMs(long connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
        return this;
    }

    public TcpClientParametersBuilder autoReconnect(boolean autoReconnect) {
        this.autoReconnect = autoReconnect;
        return this;
    }

    public TcpClientParametersBuilder reconnectInitialBackoff(Duration reconnectInitialBackoff) {
        this.reconnectInitialBackoff = reconnectInitialBackoff;
        return this;
    }

    public TcpClientParametersBuilder reconnectBackoffIncrements(Duration reconnectBackoffIncrements) {
        this.reconnectBackoffIncrements = reconnectBackoffIncrements;
        return this;
    }

    public TcpClientParametersBuilder reconnectMaxBackoff(Duration reconnectMaxBackoff) {
        this.reconnectMaxBackoff = reconnectMaxBackoff;
        return this;
    }

    public TcpClientParametersBuilder reconnectMaxRetries(Integer reconnectMaxRetries) {
        this.reconnectMaxRetries = reconnectMaxRetries;
        return this;
    }

    public TcpClientParameters build() {
        if (channelId == null || channelId.isBlank()) {
            throw new IllegalArgumentException("channelId must be provided");
        }
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("host must be provided");
        }
        Objects.requireNonNull(port, "port must be provided");
        if (inboundHandlers.isEmpty()) {
            throw new IllegalArgumentException("at least one inboundHandler must be provided");
        }
        return new TcpClientParameters(this);
    }
}

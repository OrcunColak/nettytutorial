package com.colak.netty.tcp.client;

import io.netty.channel.ChannelInboundHandler;
import io.netty.channel.ChannelOutboundHandler;
import lombok.Getter;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Getter
public class TcpClientParametersBuilder {
    /// Unique identifier for TCP client session
    String channelId;
    /// Remote server hostname or IP address
    String host;
    /// Remote server port
    Integer port;
    /// Pipeline components for decoding raw bytes into messages
    final List<ChannelInboundHandler> inboundDecoders = new ArrayList<>();
    /// Pipeline components for processing decoded messages
    final List<ChannelInboundHandler> inboundHandlers = new ArrayList<>();
    /// Pipeline components for encoding messages into raw bytes
    final List<ChannelOutboundHandler> outboundEncoders = new ArrayList<>();
    /// Maximum time to wait for the initial TCP handshake
    long connectTimeoutMs = Duration.ofSeconds(5).toMillis();
    /// Whether the client should automatically attempt to reconnect after a disconnect
    boolean autoReconnect = false;
    /// Initial wait time before the first reconnection attempt
    Duration reconnectInitialBackoff = Duration.ofSeconds(1);
    /// Amount to increase the wait time between consecutive failed attempts
    Duration reconnectBackoffIncrements = Duration.ofSeconds(1);
    /// Maximum cap for the reconnection backoff timer
    Duration reconnectMaxBackoff = Duration.ofSeconds(30);
    /// Maximum number of reconnection attempts before giving up (null for infinite)
    Integer reconnectMaxRetries = null;
    /// Callback for receiving connection state changes (CONNECTED, DISCONNECTED)
    ConnectionStatusListener statusListener;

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

    public TcpClientParametersBuilder connectTimeoutMs(Duration connectTimeout) {
        this.connectTimeoutMs = connectTimeout.toMillis();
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

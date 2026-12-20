package com.colak.netty.tcp.client;

import io.netty.channel.ChannelInboundHandler;
import io.netty.channel.ChannelOutboundHandler;
import lombok.Getter;

import java.util.List;

@Getter
public class TcpClientParameters {
    /// Unique identifier for TCP client session
    private final String channelId;
    /// Remote server hostname or IP address
    private final String host;
    /// Remote server port
    private final int port;
    /// Pipeline components for decoding raw bytes into messages
    private final List<ChannelInboundHandler> inboundDecoders;
    /// Pipeline components for processing decoded messages
    private final List<ChannelInboundHandler> inboundHandlers;
    /// Pipeline components for encoding messages into raw bytes
    private final List<ChannelOutboundHandler> outboundEncoders;
    /// Maximum time to wait for the initial TCP handshake
    private final long connectTimeoutMs;
    /// Whether the client should automatically attempt to reconnect after a disconnect
    private final boolean autoReconnect;
    /// Initial wait time before the first reconnection attempt
    private final long reconnectInitialBackoffMs;
    /// Amount to increase the wait time between consecutive failed attempts
    private final long reconnectBackoffIncrementsMs;
    /// Maximum cap for the reconnection backoff timer
    private final long reconnectMaxBackoffMs;
    /// Maximum number of reconnection attempts before giving up (null for infinite)
    private final Integer reconnectMaxRetries;
    /// Callback for receiving connection state changes (CONNECTED, DISCONNECTED)
    private final ConnectionStatusListener statusListener;


    TcpClientParameters(TcpClientParametersBuilder builder) {
        this.channelId = builder.getChannelId();
        this.host = builder.getHost();
        this.port = builder.getPort();
        this.inboundDecoders = List.copyOf(builder.getInboundDecoders());
        this.inboundHandlers = List.copyOf(builder.getInboundHandlers());
        this.outboundEncoders = List.copyOf(builder.getOutboundEncoders());
        this.connectTimeoutMs = builder.getConnectTimeoutMs();
        this.autoReconnect = builder.isAutoReconnect();
        this.reconnectInitialBackoffMs = builder.getReconnectInitialBackoff().toMillis();
        this.reconnectBackoffIncrementsMs = builder.getReconnectBackoffIncrements().toMillis();
        this.reconnectMaxBackoffMs = builder.getReconnectMaxBackoff().toMillis();
        this.reconnectMaxRetries = builder.getReconnectMaxRetries();
        this.statusListener = builder.getStatusListener();
    }

    public static TcpClientParametersBuilder builder() {
        return new TcpClientParametersBuilder();
    }
}

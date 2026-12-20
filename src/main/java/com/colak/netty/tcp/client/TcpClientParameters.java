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
    private final int connectTimeoutMs;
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
        this.channelId = builder.channelId;
        this.host = builder.host;
        this.port = builder.port;
        this.inboundDecoders = List.copyOf(builder.inboundDecoders);
        this.inboundHandlers = List.copyOf(builder.inboundHandlers);
        this.outboundEncoders = List.copyOf(builder.outboundEncoders);
        this.connectTimeoutMs = builder.connectTimeoutMs;
        this.autoReconnect = builder.autoReconnect;
        this.reconnectInitialBackoffMs = builder.reconnectInitialBackoff.toMillis();
        this.reconnectBackoffIncrementsMs = builder.reconnectBackoffIncrements.toMillis();
        this.reconnectMaxBackoffMs = builder.reconnectMaxBackoff.toMillis();
        this.reconnectMaxRetries = builder.reconnectMaxRetries;
        this.statusListener = builder.statusListener;
    }

    public static TcpClientParametersBuilder builder() {
        return new TcpClientParametersBuilder();
    }
}

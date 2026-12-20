package com.colak.netty.tcp.client.handler;

import com.colak.netty.tcp.TcpManager;
import com.colak.netty.tcp.handler.TcpConnectionIdHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import lombok.RequiredArgsConstructor;

/// Handles automatic reconnection for TCP clients when connection is lost.
@RequiredArgsConstructor
public class TcpClientRecoveryHandler extends ChannelInboundHandlerAdapter {
    private final TcpManager tcpManager;
    private final String stableClientId;
    private final boolean autoReconnect;

    /// Triggers a reconnect attempt if autoReconnect is enabled and the client has a stable identity.
    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        String connectionId = ctx.channel().attr(TcpConnectionIdHandler.CONNECTION_ID_KEY).get();
        if (connectionId != null && autoReconnect && stableClientId != null) {
            tcpManager.scheduleReconnect(stableClientId);
        }
    }
}

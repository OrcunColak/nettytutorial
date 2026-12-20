package com.colak.netty.tcp.handler;

import com.colak.netty.tcp.TcpEnvelope;
import com.colak.netty.tcp.TcpManager;
import com.colak.netty.tcp.client.ConnectionStatus;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.socket.SocketChannel;
import io.netty.util.AttributeKey;

import java.util.UUID;

/// Assigns a unique connection ID to every TCP channel and registers it with the TcpManager.
/// Then manages the Lifecycle of the Connection Identity
/// Used by both client and server connections to maintain a consistent identity for session.
public class TcpConnectionIdHandler extends ChannelInboundHandlerAdapter {
    public static AttributeKey<String> CONNECTION_ID_KEY = AttributeKey.valueOf("connectionId");

    private final TcpManager tcpManager;
    private final String stableClientId;

    /// Used by Tcp server, because server can not give a stable ID at the beginning
    public TcpConnectionIdHandler(TcpManager tcpManager) {
        this(tcpManager, null);
    }

    /// Used by Tcp client, because client can give a stable ID at the beginning
    public TcpConnectionIdHandler(TcpManager tcpManager, String stableClientId) {
        this.tcpManager = tcpManager;
        this.stableClientId = stableClientId;
    }

    /// Assigns the connection ID (stable or random) and notifies TcpManager of the active connection
    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        String connectionId = stableClientId != null ? stableClientId : UUID.randomUUID().toString();
        ctx.channel().attr(CONNECTION_ID_KEY).set(connectionId);
        if (ctx.channel() instanceof SocketChannel socketChannel) {
            tcpManager.addClientChannelIfAbsent(connectionId, socketChannel);
            tcpManager.notifyConnectionStatus(connectionId, ConnectionStatus.CONNECTED);
        }
        ctx.fireChannelActive();
    }

    /// Notifies TcpManager of the disconnection and removes the channel from the registry.
    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        String connectionId = ctx.channel().attr(CONNECTION_ID_KEY).get();
        if (connectionId != null) {
            tcpManager.notifyConnectionStatus(connectionId, ConnectionStatus.DISCONNECTED);
            tcpManager.removeClientChannel(connectionId);
        }
        ctx.fireChannelInactive();
    }
}

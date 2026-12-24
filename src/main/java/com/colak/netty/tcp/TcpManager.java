package com.colak.netty.tcp;

import com.colak.netty.core.ChannelSession;
import com.colak.netty.tcp.client.ConnectionStatus;
import com.colak.netty.tcp.client.TcpClientParameters;
import com.colak.netty.tcp.server.TcpServerBoostrapBuilder;
import com.colak.netty.tcp.server.TcpServerChannelSession;
import com.colak.netty.tcp.server.TcpServerParameters;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.socket.ServerSocketChannel;
import io.netty.channel.socket.SocketChannel;
import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Slf4j
public class TcpManager {
    private final EventLoopGroup bossGroup;
    private final EventLoopGroup workerGroup;
    private final ConcurrentMap<String, ServerSocketChannel> serverChannels = new ConcurrentHashMap<>();
    /// Shared registry of active SocketChannels (client + server-accepted connections).
    private final TcpChannelRegistry channelRegistry = new TcpChannelRegistry();
    private final ConcurrentMap<String, Boolean> pendingCreations = new ConcurrentHashMap<>();
    private final TcpClientManager clientManager;

    public TcpManager(EventLoopGroup bossGroup, EventLoopGroup workerGroup) {
        this.bossGroup = bossGroup;
        this.workerGroup = workerGroup;
        this.clientManager = new TcpClientManager(workerGroup, this, channelRegistry);
    }

    public static TcpManager createForClient(EventLoopGroup workerGroup) {
        return new TcpManager(null, workerGroup);
    }

    public void addClientChannelIfAbsent(String channelId, SocketChannel socketChannel) {
        channelRegistry.register(channelId, socketChannel);
    }

    public SocketChannel removeClientChannel(String channelId) {
        return channelRegistry.deregister(channelId);
    }

    public void removeServerChannel(String channelId) {
        serverChannels.remove(channelId);
    }

    public SocketChannel getClientChannel(String channelId) {
        return channelRegistry.lookup(channelId);
    }

    public Collection<String> getConnectionIds() {
        return channelRegistry.ids();
    }

    /// Stops reconnect attempts and removes the client from lifecycle tracking
    /// Called from TcpClientChannelSession.close()
    public void stopReconnect(String channelId) {
        clientManager.stopReconnect(channelId);
    }

    public void notifyConnectionStatus(String channelId, ConnectionStatus status) {
        clientManager.notifyConnectionStatus(channelId, status);
    }

    public ChannelSession createTcpServer(TcpServerParameters parameters) {
        String channelId = parameters.getChannelId();
        if (pendingCreations.putIfAbsent(channelId, Boolean.TRUE) != null) {
            throw new IllegalStateException("TCP Server '" + channelId + "' is already being created");
        }
        try {
            if (serverChannels.containsKey(channelId)) {
                log.warn("TCP Server {} already exists, returning existing session", channelId);
                return new TcpServerChannelSession(channelId, serverChannels.get(channelId), this);
            }
            ServerBootstrap bootstrap = new TcpServerBoostrapBuilder(bossGroup, workerGroup, this)
                    .build(parameters);
            ServerSocketChannel channel = (ServerSocketChannel) bootstrap.bind(parameters.getPort())
                    .sync()
                    .channel();
            serverChannels.put(channelId, channel);
            log.info("TCP Server {} started on port {}", channelId, parameters.getPort());
            return new TcpServerChannelSession(channelId, channel, this);
        } catch (Exception e) {
            throw new RuntimeException("Failed to bind TCP Server '%s' on port %d"
                    .formatted(channelId, parameters.getPort()), e);
        } finally {
            pendingCreations.remove(channelId);
        }
    }

    public ChannelSession createTcpClient(TcpClientParameters parameters) {
        String channelId = parameters.getChannelId();
        if (pendingCreations.putIfAbsent(channelId, Boolean.TRUE) != null) {
            throw new IllegalStateException("Tcp Server '" + channelId + "' is already being created");
        }
        try {
            return clientManager.createTcpClient(parameters);
        } finally {
            pendingCreations.remove(channelId);
        }
    }

    public void scheduleReconnect(String channelId) {
        clientManager.scheduleReconnect(channelId);
    }

    public void shutdown() {
        clientManager.shutdown();
        channelRegistry.closeAll();

        serverChannels.values().forEach(channel -> channel.close()
                .addListener((ChannelFuture future) -> {
                    if (!future.isSuccess()) {
                        log.error("Failed to close TCP server channel", future.cause());
                    }
                }));
        serverChannels.clear();
    }
}

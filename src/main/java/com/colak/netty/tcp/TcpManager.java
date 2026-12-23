package com.colak.netty.tcp;

import com.colak.netty.core.ChannelSession;
import com.colak.netty.tcp.client.ConnectionStatus;
import com.colak.netty.tcp.client.ConnectionStatusListener;
import com.colak.netty.tcp.client.TcpClientBootstrapBuilder;
import com.colak.netty.tcp.client.TcpClientChannelSession;
import com.colak.netty.tcp.client.TcpClientParameters;
import com.colak.netty.tcp.client.TcpClientReconnector;
import com.colak.netty.tcp.client.TcpClientState;
import com.colak.netty.tcp.server.TcpServerBoostrapBuilder;
import com.colak.netty.tcp.server.TcpServerChannelSession;
import com.colak.netty.tcp.server.TcpServerParameters;
import io.netty.bootstrap.Bootstrap;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.socket.ServerSocketChannel;
import io.netty.channel.socket.SocketChannel;
import lombok.extern.slf4j.Slf4j;

import java.net.InetSocketAddress;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Slf4j
public class TcpManager {
    private final EventLoopGroup bossGroup;
    private final EventLoopGroup workerGroup;
    private final TcpClientReconnector reconnector;
    private final ConcurrentMap<String, ServerSocketChannel> serverChannels = new ConcurrentHashMap<>();
    /// Active Tcp client registry: both server-accepted child connections
    /// and direct client connections (user-provided channelId keys)
    private final ConcurrentMap<String, SocketChannel> clientChannels = new ConcurrentHashMap<>();
    /// Consolidated client lifecycle state
    private final ConcurrentMap<String, TcpClientState> clientStates = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Boolean> pendingCreations = new ConcurrentHashMap<>();

    public TcpManager(EventLoopGroup bossGroup, EventLoopGroup workerGroup) {
        this.bossGroup = bossGroup;
        this.workerGroup = workerGroup;
        this.reconnector = new TcpClientReconnector(workerGroup);
    }

    public static TcpManager createForClient(EventLoopGroup workerGroup) {
        return new TcpManager(null, workerGroup);
    }

    public void addClientChannelIfAbsent(String channelId, SocketChannel socketChannel) {
        clientChannels.putIfAbsent(channelId, socketChannel);
    }

    public SocketChannel removeClientChannel(String channelId) {
        return clientChannels.remove(channelId);
    }

    public void removeServerChannel(String channelId) {
        serverChannels.remove(channelId);
    }

    public SocketChannel getClientChannel(String channelId) {
        return clientChannels.get(channelId);
    }

    public Collection<String> getConnectionIds() {
        return clientChannels.keySet();
    }

    /// Stops reconnect attempts and removes the client from lifecycle tracking
    /// Called from TcpClientChannelSession.close()
    public void stopReconnect(String channelId) {
        TcpClientState state = clientStates.remove(channelId);
        if (state != null) {
            reconnector.stopReconnect(state);
        }
    }

    public void notifyConnectionStatus(String channelId, ConnectionStatus status) {
        TcpClientState state = clientStates.get(channelId);
        if (state != null) {
            ConnectionStatusListener listener = state.getStatusListener();
            if (listener != null) {
                listener.onStatusChanged(channelId, status);
            }
        }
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
            if (clientStates.containsKey(channelId)) {
                log.warn("TCP Client {} already exists, returning existing session", channelId);
                return new TcpClientChannelSession(channelId, this);
            }
            TcpClientState clientState = new TcpClientState(channelId, parameters);
            clientStates.put(channelId, clientState);
            try {
                performInitialConnect(parameters);
            } catch (Exception e) {
                if (parameters.isAutoReconnect()) {
                    scheduleReconnect(channelId);
                } else {
                    clientStates.remove(channelId);
                    throw new RuntimeException("Failed to connect TCP Client '%s' to %s:%d"
                            .formatted(channelId, parameters.getHost(), parameters.getPort()), e);
                }
            }
            return new TcpClientChannelSession(channelId, this);
        } finally {
            pendingCreations.remove(channelId);
        }
    }

    /// Netty unblocks connect().sync() BEFORE firing channelActive on the event loop,
    /// so TcpConnectionIdHandler has not yet added to channel to the connections map.
    /// We add defensively here so callers can look up the channel immediately after
    /// createTcpClient(). The eventual channelActive on the event loop is a no-op
    /// because putIfAbsent() will silently deduplicate
    private void performInitialConnect(TcpClientParameters parameters) throws InterruptedException {
        Bootstrap bootstrap = new TcpClientBootstrapBuilder(workerGroup, this)
                .build(parameters);
        InetSocketAddress remoteAddress = new InetSocketAddress(parameters.getHost(), parameters.getPort());
        SocketChannel channel = (SocketChannel) bootstrap.connect(remoteAddress)
                .sync()
                .channel();
        clientChannels.putIfAbsent(parameters.getChannelId(), channel);
        log.info("TCP client {} connected to {}:{}", parameters.getChannelId(), parameters.getHost(),
                parameters.getPort());
    }

    public void scheduleReconnect(String channelId) {
        TcpClientState state = clientStates.remove(channelId);
        if (state == null || !state.getParameters().isAutoReconnect()) {
            return;
        }
        if (reconnector.isMaxRetriesExceeded(state)) {
            log.warn("Max reconnect retries reached for TCP client {}", channelId);
            clientStates.remove(channelId);
            return;
        }
        reconnector.scheduleReconnect(state, () -> attemptReconnect(channelId));
    }

    private void attemptReconnect(String channelId) {
        TcpClientState state = clientStates.get(channelId);
        if (state == null) {
            log.warn("Reconnect cancelled for TCP client {} (client removed))", channelId);
            return;
        }

        Bootstrap bootstrap = new TcpClientBootstrapBuilder(workerGroup, this)
                .build(state.getParameters());
        InetSocketAddress remoteAddress = new InetSocketAddress(state.getParameters().getHost(),
                state.getParameters().getPort());
        bootstrap.connect(remoteAddress).addListener((ChannelFuture future) -> {
            if (future.isSuccess()) {
                if (clientStates.get(channelId) == null) {
                    log.info("Discarding late reconnect for TCP client {} (session already closed", channelId);
                    future.channel().close().addListener((ChannelFuture closeFuture) -> {
                        if (!closeFuture.isSuccess()) {
                            log.error("Failed to discard late reconnect for {}", channelId, closeFuture.cause());
                        }
                    });
                    return;
                }
                // TcpConnectionIdHandler.channelActive will add to connection map
                // a moment later on the same event loop thread, so no putIfAbsent needed.
                state.clearReconnectAttemptCount();
                log.info("TCP client {} reconnected successfully", channelId);
            } else {
                log.error("Reconnect attempt failed for TCP client {}: {}", channelId,
                        future.cause().getMessage());
                scheduleReconnect(channelId);
            }
        });
    }

    public void shutdown() {
        clientStates.values().forEach(reconnector::stopReconnect);
        clientStates.clear();

        clientChannels.values().forEach(channel -> channel.close()
                .addListener((ChannelFuture future) -> {
                    if (!future.isSuccess()) {
                        log.error("Failed to close TCP connection ", future.cause());
                    }
                }));
        clientChannels.clear();

        serverChannels.values().forEach(channel -> channel.close()
                .addListener((ChannelFuture future) -> {
                    if (!future.isSuccess()) {
                        log.error("Failed to close TCP server channel", future.cause());
                    }
                }));
        serverChannels.clear();
    }
}

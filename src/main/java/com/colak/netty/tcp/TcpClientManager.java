package com.colak.netty.tcp;

import com.colak.netty.core.ChannelSession;
import com.colak.netty.tcp.client.ConnectionStatus;
import com.colak.netty.tcp.client.ConnectionStatusListener;
import com.colak.netty.tcp.client.TcpClientBootstrapBuilder;
import com.colak.netty.tcp.client.TcpClientChannelSession;
import com.colak.netty.tcp.client.TcpClientParameters;
import com.colak.netty.tcp.client.TcpClientReconnector;
import com.colak.netty.tcp.client.TcpClientState;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import lombok.extern.slf4j.Slf4j;

import java.net.InetSocketAddress;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/// Manages tcp client lifecycle; initial connection, auto-reconnect, and status notification.
/// Internal collaborator of [TcpManager]; referenced only by it. The shared channel registry
/// is owned by TcpManager and injected here.
@Slf4j
class TcpClientManager {
    private final EventLoopGroup workerGroup;
    private final TcpManager tcpManager;
    private final TcpChannelRegistry channelRegistry;
    private final ConcurrentMap<String, TcpClientState> clientStates = new ConcurrentHashMap<>();
    private final TcpClientReconnector reconnector;

    public TcpClientManager(EventLoopGroup workerGroup, TcpManager tcpManager, TcpChannelRegistry channelRegistry) {
        this.workerGroup = workerGroup;
        this.tcpManager = tcpManager;
        this.channelRegistry = channelRegistry;
        this.reconnector = new TcpClientReconnector(workerGroup);
    }

    public ChannelSession createTcpClient(TcpClientParameters parameters) {
        String channelId = parameters.getChannelId();
        if (clientStates.containsKey(channelId)) {
            log.warn("TCP client {} already exists, returning existing session", channelId);
            return new TcpClientChannelSession(channelId, tcpManager);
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
                notifyConnectionStatus(channelId, ConnectionStatus.DISCONNECTED);
                throw new RuntimeException("Failed to connect TCP Client '%s' to %s:%d"
                        .formatted(channelId, parameters.getHost(), parameters.getPort()), e);
            }
        }
        return new TcpClientChannelSession(channelId, tcpManager);
    }

    /// Netty unblocks connect().sync() BEFORE firing channelActive on the event loop,
    /// so TcpConnectionIdHandler has not yet added to channel to the connections map.
    /// We add defensively here so callers can look up the channel immediately after
    /// createTcpClient(). The eventual channelActive on the event loop is a no-op
    /// because putIfAbsent() will silently deduplicate
    private void performInitialConnect(TcpClientParameters parameters) throws InterruptedException {
        Bootstrap bootstrap = new TcpClientBootstrapBuilder(workerGroup, tcpManager)
                .build(parameters);
        InetSocketAddress remoteAddress = new InetSocketAddress(parameters.getHost(), parameters.getPort());
        SocketChannel channel = (SocketChannel) bootstrap.connect(remoteAddress)
                .sync()
                .channel();
        channelRegistry.register(parameters.getChannelId(), channel);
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

        Bootstrap bootstrap = new TcpClientBootstrapBuilder(workerGroup, tcpManager)
                .build(state.getParameters());
        InetSocketAddress remoteAddress = new InetSocketAddress(state.getParameters().getHost(),
                state.getParameters().getPort());
        bootstrap.connect(remoteAddress)
                .addListener((ChannelFuture future) -> {
                    if (future.isSuccess()) {
                        if (clientStates.get(channelId) == null) {
                            log.info("Discarding late reconnect for TCP client {} (session already closed", channelId);
                            future.channel().close().addListener((ChannelFuture closeFuture) -> {
                                if (!closeFuture.isSuccess()) {
                                    log.error("Failed to discard late reconnect for {}", channelId,
                                            closeFuture.cause());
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

    /// Stops reconnect attempts and removes the client from lifecycle tracking
    /// Called from TcpClientChannelSession.close()
    public void stopReconnect(String channelId) {
        TcpClientState state = clientStates.remove(channelId);
        if (state != null) {
            reconnector.stopReconnect(state);
        }
    }

    public void notifyConnectionStatus(String channelId, ConnectionStatus status) {
        TcpClientState state = clientStates.remove(channelId);
        if (state != null) {
            ConnectionStatusListener listener = state.getStatusListener();
            if (listener != null) {
                listener.onStatusChanged(channelId, status);
            }
        }
    }

    /// Stops all reconnect attempts and clears client lifecycle state.
    public void shutdown() {
        clientStates.values().forEach(reconnector::stopReconnect);
        clientStates.clear();
    }
}

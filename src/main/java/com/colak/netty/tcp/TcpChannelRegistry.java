package com.colak.netty.tcp;

import io.netty.channel.ChannelFuture;
import io.netty.channel.socket.SocketChannel;
import lombok.extern.slf4j.Slf4j;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/// Neutral registry of active SocketChannels, shared by the server and client paths.
/// Holds both direct client connections (stable channelId keys) and
/// server-accepted child connections (UUID keys)
@Slf4j
class TcpChannelRegistry {
    private final ConcurrentMap<String, SocketChannel> channels = new ConcurrentHashMap<>();

    public void register(String channelId, SocketChannel channel) {
        channels.putIfAbsent(channelId, channel);
    }

    public SocketChannel deregister(String channelId) {
        return channels.remove(channelId);
    }

    public SocketChannel lookup(String channelId) {
        return channels.get(channelId);
    }

    public Set<String> ids() {
        return channels.keySet();
    }

    /// Closes every registered connection and clears the registry. Used on shutdown.
    public void closeAll() {
        channels.values().forEach(channel -> channel.close()
                .addListener((ChannelFuture future) -> {
                    if (!future.isSuccess()) {
                        log.error("Failed to close TCP connection ", future.cause());
                    }
                }));
        channels.clear();
    }
}

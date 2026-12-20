package com.colak.netty.tcp.client;

@FunctionalInterface
public interface ConnectionStatusListener {

    void onStatusChanged(String channelId, ConnectionStatus status);
}

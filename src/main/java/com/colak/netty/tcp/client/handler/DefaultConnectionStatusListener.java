package com.colak.netty.tcp.client.handler;

import com.colak.netty.tcp.client.ConnectionStatus;
import com.colak.netty.tcp.client.ConnectionStatusListener;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DefaultConnectionStatusListener implements ConnectionStatusListener {

    @Override
    public void onStatusChanged(String channelId, ConnectionStatus status) {
        log.info("TCP connection status changes for channel {} : {}", channelId, status);
    }
}

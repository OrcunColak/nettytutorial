package com.colak.netty.tcp.handler;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import lombok.extern.slf4j.Slf4j;

/// Final safety net for the TCP pipeline.
/// Catches all unhandled exceptions from previous handlers, logs them with the connection ID,
/// and closes the channel to prevent corrupt states or zombie connections.
@Slf4j
public class TcpExceptionHandler extends ChannelInboundHandlerAdapter {

    /// End of pipeline : catches all exceptions, logs, closes channel
    /// Logs the exception with the connection ID and closes the channel to ensure a clean state
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        String connectionId = ctx.channel().attr(TcpConnectionIdHandler.CONNECTION_ID_KEY).get();
        log.error("Unhandled exception on TCP connection: {}", connectionId, cause);
        ctx.close().addListener(future -> {
            if (!future.isSuccess()) {
                log.error("Failed to close the TCP channel: {}", connectionId, future.cause());
            }
        });
    }
}

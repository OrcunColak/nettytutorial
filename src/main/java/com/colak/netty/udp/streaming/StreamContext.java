package com.colak.netty.udp.streaming;

import com.colak.netty.udp.rpc.handler.RpcResponseInboundHandler;
import io.netty.channel.EventLoop;
import io.netty.util.concurrent.ScheduledFuture;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/// Manages the lifecycle and timeout of a logical UDP streaming session.
///
/// Note : We use a manual scheduled task on the EventLoop instead of Netty's 'IdleStateHandler'
/// This is because 'IdleStateHandler' is appropriate for TCP, where it tracks physical channel inactivity, but here
/// we are only tracking inactivity while only in stream mode.
public final class StreamContext<T> {
    private final StreamingResponseHandler<T> handler;
    private final RpcResponseInboundHandler responseHandler;
    private final EventLoop eventLoop;
    private final Duration timeout;

    private ScheduledFuture<?> timeoutFuture;

    private boolean closed;
    private boolean timedOut;

    public StreamContext(StreamingResponseHandler<T> handler,
                         RpcResponseInboundHandler responseHandler,
                         EventLoop eventLoop,
                         Duration timeout) {

        this.handler = handler;
        this.responseHandler = responseHandler;
        this.eventLoop = eventLoop;
        this.timeout = timeout;

        handler.bindLifecycle(this::close);
    }

    public void start() {
        responseHandler.setStreamContext(this);
        scheduleTimeout();
    }

    public StreamHandlingResult onMessage(Object msg) {
        if (closed || timedOut) {
            // Send to inbound handler
            return StreamHandlingResult.CONTINUE;
        }

        rescheduleTimeout();
        return handler.internalHandleMessage(msg);
    }

    public void close() {
        if (!closed && !timedOut) {
            closed = true;
            cancelTimeout();
            responseHandler.clearStreamContext();
            handler.onStreamClosed();
        }
    }

    private void timeoutInternal() {
        if (!closed && !timedOut) {
            timedOut = true;
            cancelTimeout();
            responseHandler.clearStreamContext();
            handler.onStreamTimeout();
        }
    }

    /// ===== Timeout logic =====
    private void scheduleTimeout() {
        timeoutFuture = eventLoop.schedule(this::timeoutInternal, timeout.toMillis(), TimeUnit.MILLISECONDS);
    }

    private void rescheduleTimeout() {
        cancelTimeout();
        scheduleTimeout();
    }

    private void cancelTimeout() {
        if (timeoutFuture != null) {
            timeoutFuture.cancel(false);
            timeoutFuture = null;
        }
    }
}

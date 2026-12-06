package com.colak.netty.core;

import io.netty.channel.EventLoopGroup;
import io.netty.util.concurrent.EventExecutor;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;

/// Monitors Netty EventLoops to detect blockage (starvation)
/// It schedules a heartbeat task on each executor; if the actual execution time
/// drifts significantly from the expected time, it indicates the event loop is blocked.
@Slf4j
public class EventLoopMonitor {
    /// Period of the timer
    private static final long PERIOD_MS = 1_000;
    private static final long PERIOD_NANOS = TimeUnit.MILLISECONDS.toNanos(PERIOD_MS);
    /// Ig blocked for more than 2 seconds, log warning
    private static final long THRESHOLD_NANOS = TimeUnit.MILLISECONDS.toNanos(2_000);

    private EventLoopMonitor() {
    }

    public static void monitor(EventLoopGroup group) {
        for (EventExecutor executor : group) {
            var future = executor.scheduleAtFixedRate(new HeartBeatTask(), PERIOD_MS, PERIOD_MS, TimeUnit.MILLISECONDS);
            if (!future.isSuccess()) {
                Throwable cause = future.cause();
                log.error("EventLoopMonitor task failed critically", cause);
            }
        }
    }

    private static class HeartBeatTask implements Runnable {
        private long expectedTime = System.nanoTime() + PERIOD_NANOS;

        @Override
        public void run() {
            try {
                long now = System.nanoTime();
                long expected = expectedTime;
                expectedTime += PERIOD_NANOS;
                if (now >= expected + THRESHOLD_NANOS) {
                    long delayMs = TimeUnit.NANOSECONDS.toMillis(now - expectedTime);
                    log.warn("Netty EventLoop delayed by {} ms. Thread: {}", delayMs, Thread.currentThread().getName());
                }
            } catch (Throwable t) {
                log.error("Unexpected error in EventLoopMonitor heartbeat", t);
            }
        }
    }
}

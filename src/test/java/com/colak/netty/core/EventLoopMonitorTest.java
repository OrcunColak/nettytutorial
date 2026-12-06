package com.colak.netty.core;


import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.MultiThreadIoEventLoopGroup;
import io.netty.channel.nio.NioIoHandler;
import io.netty.util.concurrent.DefaultThreadFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventLoopMonitorTest {
    private EventLoopGroup group;
    private ListAppender<ILoggingEvent> listAppender;
    private Logger logger;

    @BeforeEach
    void setUp() {
        // Create a group with 1 thread to ensure we can block the loop
        ThreadFactory threadFactory = new DefaultThreadFactory("test-pool");
        group = new MultiThreadIoEventLoopGroup(1, threadFactory, NioIoHandler.newFactory());

        // Setup log appender to capture warnings
        logger = (Logger) LoggerFactory.getLogger(EventLoopMonitor.class);
        listAppender = new ListAppender<>();
        listAppender.start();
        logger.addAppender(listAppender);
    }

    @AfterEach
    void tearDown() {
        group.shutdownGracefully();
        logger.detachAppender(listAppender);
    }

    @Test
    void shouldLogWarningWhenEventLoopIsBlocked() {
        // Given
        EventLoopMonitor.monitor(group);

        // When : Block the only available thread for 5 seconds
        // Threshold is 2s, so this should comfortably trigger a warning
        group.submit(() -> {
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            boolean hasWarning = listAppender.list.stream()
                    .anyMatch(event -> event.getLevel() == Level.WARN
                                       && event.getFormattedMessage().contains("Netty EventLoop delayed by"));
            assertTrue(hasWarning, "Expected a warning log about Netty EventLoop delay");
        });
    }

    @Test
    void shouldNotLogWarningWhenEventLoopIsHealthy() {
        // Given
        EventLoopMonitor.monitor(group);

        // When : Wait for a few heartbeats without blocking
        group.submit(() -> {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        boolean hasWarning = listAppender.list.stream()
                .anyMatch(event -> event.getLevel() == Level.WARN
                                   && event.getFormattedMessage().contains("Netty EventLoop delayed by"));
        assertFalse(hasWarning, "Expected no warning log about Netty EventLoop delay");
    }

}
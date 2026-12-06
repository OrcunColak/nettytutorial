package com.colak.netty.core;

public class NettyManagerBuilder {
    private int bossThreads = 0;    // means no TCP support
    private int workerThreads = 1;
    private int offloadSchedulerThreads = 0;
    private String threadNamePrefix = "netty";
    /// If true, monitors Netty EventLoops for blockage (starvation) and logs warnings is tasks are delayed.
    private boolean monitorLoops = true;

    NettyManagerBuilder() {
    }

    public NettyManagerBuilder bossThreads(int bossThreads) {
        this.bossThreads = bossThreads;
        return this;
    }

    public NettyManagerBuilder workerThreads(int workerThreads) {
        this.workerThreads = workerThreads;
        return this;
    }

    public NettyManagerBuilder offloadSchedulerThreads(int offloadSchedulerThreads) {
        this.offloadSchedulerThreads = offloadSchedulerThreads;
        return this;
    }

    public NettyManagerBuilder threadNamePrefix(String threadNamePrefix) {
        this.threadNamePrefix = threadNamePrefix;
        return this;
    }

    /// Alias for bossThreads
    public NettyManagerBuilder enableTcp(int bossThreads) {
        return bossThreads(bossThreads);
    }

    /// Alias for bossThreads
    public NettyManagerBuilder disableTcp() {
        return bossThreads(0);
    }

    public NettyManagerBuilder disableMonitoring() {
        this.monitorLoops = false;
        return this;
    }

    public NettyManager build() {
        if (bossThreads < 0) {
            throw new IllegalStateException("bossThreads must be non-negative");
        }
        if (workerThreads <= 0) {
            throw new IllegalStateException("workerThreads must be positive");
        }
        if (offloadSchedulerThreads < 0) {
            throw new IllegalStateException("offloadSchedulerThreads must be non-negative");
        }
        return new NettyManager(this);
    }

    /// Package private getters for NettyManager constructor
    int getBossThreads() {
        return bossThreads;
    }

    int getWorkerThreads() {
        return workerThreads;
    }

    boolean hasOffloadSchedulerThreads() {
        return offloadSchedulerThreads > 0;
    }

    int getOffloadSchedulerThreads() {
        return offloadSchedulerThreads;
    }

    String getThreadNamePrefix() {
        return threadNamePrefix;
    }

    boolean isMonitorLoops() {
        return monitorLoops;
    }
}

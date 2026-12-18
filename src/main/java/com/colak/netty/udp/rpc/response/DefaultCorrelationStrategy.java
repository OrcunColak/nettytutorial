package com.colak.netty.udp.rpc.response;

/// Default implementation that returns the actual message without any correlation
public class DefaultCorrelationStrategy implements CorrelationStrategy {
    @Override
    public Object fromRequest(Object request) {
        return request;
    }

    @Override
    public Object fromResponse(Object response) {
        return response;
    }
}

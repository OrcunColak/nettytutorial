package com.colak.netty.udp.rpc.response;

/// We need correlation only if we can have multiple outstanding requests and cannot otherwise identify which request
/// a response belongs to.
public interface CorrelationStrategy {

    Object fromRequest(Object request);

    Object fromResponse(Object response);

    default boolean isErrorResponse(Object response) {
        return false;
    }

    /// After a response is correlated, this method allows us to transform the response if necessary.
    /// If not necessary, by default return the response as is
    default Object toCompletionValue(Object response) {
        return response;
    }
}


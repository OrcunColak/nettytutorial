package com.colak.netty.udp.streaming;

/// Result of handling a message in a streaming session.
public enum StreamHandlingResult {
    /// The message was handled as part of the stream
    /// No further processing (firing to next handler) should occur.
    CONSUMED,

    /// The message was not handled as part of the stream, it should still be processed
    /// by the RPC response handler (e.g. for correlation or propagation)
    CONTINUE;
}

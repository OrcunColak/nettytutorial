package com.colak.netty.udp.streaming;

public abstract class StreamingResponseHandler<T> {
    private Runnable closeRequest;

    /// This is called when stream is started
    void bindLifecycle(Runnable closeRequest) {
        this.closeRequest = closeRequest;
    }

    /// Called by user code to close the stream
    protected final void requestClose() {
        if (closeRequest != null) {
            closeRequest.run();
        }
    }

    final StreamHandlingResult internalHandleMessage(Object message) {
        T t = cast(message);
        return onHandleMessage(t);
    }

    protected abstract StreamHandlingResult onHandleMessage(T message);

    protected void onStreamClosed() {
    }

    protected void onStreamTimeout() {
    }

    @SuppressWarnings("unchecked")
    protected T cast(Object response) {
        return (T) (response);
    }
}

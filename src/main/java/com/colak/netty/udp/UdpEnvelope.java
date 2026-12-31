package com.colak.netty.udp;

import lombok.Getter;
import lombok.Setter;

import java.net.InetAddress;
import java.net.InetSocketAddress;

/// Use this class to wrap a message as UDP
@Getter
@Setter
public class UdpEnvelope<T> {
    private final T payload;
    private final InetSocketAddress socketAddress;
    private final byte[] rawBytes;
    private boolean marked;

    public UdpEnvelope(T payload, String ip, int port) {
        this(payload, new InetSocketAddress(ip, port));
    }

    public UdpEnvelope(T payload, InetSocketAddress socketAddress) {
        this(payload, socketAddress, null);
    }

    public UdpEnvelope(T payload, InetSocketAddress socketAddress, byte[] rawBytes) {
        this.payload = payload;
        this.socketAddress = socketAddress;
        this.rawBytes = rawBytes;
    }

    /// Ip Address
    public InetAddress getAddress() {
        return socketAddress.getAddress();
    }

    @Override
    public String toString() {
        return "UdpEnvelope{" +
               "payload=" + payload.toString() +
               ", socketAddress=" + socketAddress +
               "}";
    }
}

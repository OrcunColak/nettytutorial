package com.colak.utils.udp.sender.udpsender;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.util.concurrent.atomic.AtomicBoolean;

/// Provides a simple wrapper around [DatagramSocket] to send UDP packets.
/// This class handles the socket lifecycle and provides a simplified interface for
/// sending data with configurable error handling.
@Slf4j
public class UdpSender implements AutoCloseable {
    private final DatagramSocket datagramSocket;
    private final AtomicBoolean closed = new AtomicBoolean(false);

    /// Creates a UdpSender with a randomly assigned local port
    ///
    /// @throws SocketException is the socket could not be opened.
    public UdpSender() throws SocketException {
        this.datagramSocket = new DatagramSocket();
    }

    /// Creates a UdpSender bound to the specified local port
    ///
    /// @param port The local port to bind to.
    /// @throws SocketException is the socket could not be opened.
    public UdpSender(int port) throws SocketException {
        this.datagramSocket = new DatagramSocket(port);
    }

    /// Creates a UdpSender bound to the specified address and port.
    ///
    /// @param address The local socket address to bind to.
    /// @throws SocketException is the socket could not be opened.
    public UdpSender(InetSocketAddress address) throws SocketException {
        this.datagramSocket = new DatagramSocket(address);
    }

    /// Simple send method (fire and forget)
    public void send(UdpParams params) {
        validateSocket();
        try {
            datagramSocket.send(params.toDatagramPacket());
        } catch (IOException exception) {
            handleSendError(params, exception);
        }
    }

    public void send(byte[] payload, InetSocketAddress destination) {
        validateSocket();
        try {
            datagramSocket.send(UdpParams.toDatagramPacket(payload, destination));
        } catch (IOException exception) {
            logSendError(destination, exception);
        }
    }

    private void handleSendError(UdpParams params, IOException exception) {
        logSendError(params.getDestinationAddress(), exception);

        if (params.isThrowOnIOException()) {
            throw new RuntimeException("Failed to send UDP packet", exception);
        }
    }

    private static void logSendError(InetSocketAddress destination, IOException exception) {
        log.error("Error sending DatagramPacket to {}:{}",
                destination.getHostString(), destination.getPort(), exception);
    }

    /// Verifies the socket is still open before attempting an operation.
    ///
    /// @throws IllegalStateException is the sender has been closed.
    private void validateSocket() {
        if (isClosed()) {
            throw new IllegalStateException("UdpCommunicator is closed");
        }
    }

    // Resource management

    /// Closes the underlying DatagramSocket and marks the sender as closed.
    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) {
            datagramSocket.close();
        }
    }

    /// Checks whether the sender has been closed.
    ///
    /// @return true is the socket is closed, false otherwise
    public boolean isClosed() {
        return closed.get();
    }

    /// Returns the local port number that this socket is bound to.
    ///
    /// @return The local port.
    public int getLocalPort() {
        return datagramSocket.getLocalPort();
    }

    /// Returns the local InetAddress that this socket is bound to.
    ///
    /// @return The local address
    public InetAddress getLocalAddress() {
        return datagramSocket.getLocalAddress();
    }
}

package org.necrotic.client.net;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

public final class ConnectionRegression {

    public static void main(String[] args) throws Exception {
        InetAddress local = InetAddress.getLoopbackAddress();
        try (ServerSocket listener = new ServerSocket(0, 1, local);
             Socket client = new Socket(local, listener.getLocalPort());
             Socket peer = listener.accept()) {
            peer.setSoTimeout(3000);
            AtomicReference<Runnable> writer = new AtomicReference<>();
            Connection connection = new Connection(client, writer::set);
            Thread writerThread = null;
            try {
                byte[] first = new byte[4895];
                Arrays.fill(first, (byte) 3);
                connection.queueBytes(first.length, first);
                try {
                    connection.queueBytes(10, new byte[10]);
                    throw new AssertionError("Overflow should be rejected");
                } catch (IOException expected) {
                    // No part of this attempted packet should enter the ring.
                }
                writerThread = new Thread(writer.get(), "connection-regression-writer");
                writerThread.start();
                if (!Arrays.equals(first, peer.getInputStream().readNBytes(first.length))) {
                    throw new AssertionError("Outbound packet was damaged");
                }
                // Wait for the writer's queue pointer to advance, then send
                // bytes wrapping across the end of the internal ring.
                byte[] second = new byte[200];
                Arrays.fill(second, (byte) 7);
                boolean queued = false;
                for (int attempt = 0; attempt < 100 && !queued; attempt++) {
                    try {
                        connection.queueBytes(second.length, second);
                        queued = true;
                    } catch (IOException e) {
                        Thread.sleep(10);
                    }
                }
                if (!queued || !Arrays.equals(second, peer.getInputStream().readNBytes(second.length))) {
                    throw new AssertionError("Ring wraparound or overflow leaked bytes");
                }
                System.out.println("Client connection regression: PASS");
            } finally {
                connection.close();
                if (writerThread != null) {
                    writerThread.join(3000);
                    if (writerThread.isAlive()) {
                        throw new AssertionError("Writer thread did not shut down");
                    }
                }
            }
        }
    }
}

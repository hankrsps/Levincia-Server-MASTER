package org.necrotic.client.net;

import org.necrotic.client.GameRenderer;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.function.Consumer;

public final class Connection implements Runnable {

    private static final int BUFFER_SIZE = 5000;
    private static final int MAX_PENDING = 4900;
    private final Consumer<Runnable> writerStarter;
    private final byte[] buffer = new byte[BUFFER_SIZE];
    private final InputStream in;
    private final OutputStream out;
    private final Socket socket;
    private int buffIndex;
    private int writeIndex;
    private volatile boolean closed;
    // Guarded by this connection's monitor.
    private boolean writing;
    private boolean error;

    public Connection(GameRenderer applet, Socket socket) throws IOException {
        this(socket, task -> applet.startRunnable(task, 3));
    }

    // Testable without constructing an AWT game window.
    Connection(Socket socket, Consumer<Runnable> writerStarter) throws IOException {
        this.writerStarter = writerStarter;
        this.socket = socket;
        socket.setSoTimeout(30000);
        socket.setTcpNoDelay(true);
        in = socket.getInputStream();
        out = socket.getOutputStream();
    }

    public int available() throws IOException {
        return closed ? 0 : in.available();
    }

    public void close() {
        synchronized (this) {
            if (closed) {
                return;
            }
            closed = true;
            writing = false;
            notifyAll();
        }
        // Closing the socket also closes both streams and wakes blocked I/O.
        // Do not hold the queue lock while closing the connection.
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }

    public void flushInputStream(byte[] destination, int length) throws IOException {
        if (closed) {
            throw new EOFException("Connection closed");
        }
        if (length < 0 || length > destination.length) {
            throw new IOException("Invalid read length");
        }
        int total = 0;
        while (total < length) {
            int count = in.read(destination, total, length - total);
            if (count <= 0) {
                throw new EOFException("Connection closed during packet read");
            }
            total += count;
        }
    }

    public synchronized void queueBytes(int length, byte[] source) throws IOException {
        if (closed || error) {
            throw new IOException("Connection is closed or writer failed");
        }
        if (source == null || length < 0 || length > source.length) {
            throw new IOException("Invalid packet length");
        }
        int pending = (buffIndex - writeIndex + BUFFER_SIZE) % BUFFER_SIZE;
        // Reject the whole packet before writing any bytes. The old code could
        // leave a partial outbound packet in the ring when it overflowed.
        if (length > MAX_PENDING - pending) {
            throw new IOException("Outbound packet buffer overflow");
        }
        int first = Math.min(length, BUFFER_SIZE - buffIndex);
        System.arraycopy(source, 0, buffer, buffIndex, first);
        System.arraycopy(source, first, buffer, 0, length - first);
        buffIndex = (buffIndex + length) % BUFFER_SIZE;

        if (length > 0 && !writing) {
            writing = true;
            writerStarter.accept(this);
        }
        notifyAll();
    }

    public int read() throws IOException {
        if (closed) {
            throw new EOFException("Connection closed");
        }
        return in.read();
    }

    @Override
    public void run() {
        try {
            while (true) {
                final int offset;
                final int count;
                synchronized (this) {
                    while (writing && !closed && buffIndex == writeIndex) {
                        wait();
                    }
                    if (!writing || closed) {
                        return;
                    }
                    offset = writeIndex;
                    count = buffIndex >= writeIndex ? buffIndex - writeIndex : BUFFER_SIZE - writeIndex;
                }

                // The consumer owns this segment until writeIndex advances.
                out.write(buffer, offset, count);
                boolean drained;
                synchronized (this) {
                    writeIndex = (writeIndex + count) % BUFFER_SIZE;
                    drained = buffIndex == writeIndex;
                }
                if (drained) {
                    out.flush();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            failWriter();
        } catch (IOException e) {
            failWriter();
        }
    }

    private void failWriter() {
        synchronized (this) {
            error = true;
            writing = false;
            notifyAll();
        }
        close();
    }
}

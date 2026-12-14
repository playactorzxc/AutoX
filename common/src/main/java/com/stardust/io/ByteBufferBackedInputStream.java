package com.stardust.io;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;

/**
 * 由 Kotlin {@code class ByteBufferBackedInputStream(private var buf: ByteBuffer) : InputStream()} 转换而来。
 */
public class ByteBufferBackedInputStream extends InputStream {

    private ByteBuffer buf;

    public ByteBufferBackedInputStream(ByteBuffer buf) {
        this.buf = buf;
    }

    @Override
    public int read() throws IOException {
        if (!buf.hasRemaining()) {
            return -1;
        }
        return buf.get() & 0xFF;
    }

    @Override
    public int read(byte[] bytes, int off, int len) throws IOException {
        if (!buf.hasRemaining()) {
            return -1;
        }
        int read = Math.min(len, available());
        buf.get(bytes, off, read);
        buf.position(buf.position() - read);
        return read;
    }

    @Override
    public int available() {
        return buf.position();
    }
}

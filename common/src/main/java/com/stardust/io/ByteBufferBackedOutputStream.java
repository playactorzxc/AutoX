package com.stardust.io;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;

/**
 * 由 Kotlin {@code class ByteBufferBackedOutputStream(private var buf: ByteBuffer) : OutputStream()} 转换而来。
 */
public class ByteBufferBackedOutputStream extends OutputStream {

    private ByteBuffer buf;

    public ByteBufferBackedOutputStream(ByteBuffer buf) {
        this.buf = buf;
    }

    @Override
    public void write(int b) throws IOException {
        buf.put((byte) b);
    }

    @Override
    public void write(byte[] bytes, int off, int len) throws IOException {
        buf.put(bytes, off, len);
    }

}

package com.jspids.script;

import javax.imageio.ImageIO;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Multi-format reader returned by {@code Resources.read(...)} and {@code Files.readData(...)}.
 *
 * <p>Implements {@link CharSequence} and returns {@link #asString()} from {@link #toString()} so
 * scripts that pass the result directly into {@code JSON.parse(Files.readData(...))} and scripts
 * that call {@code Files.readData(...).asString()} both work cleanly.</p>
 */
public final class DataReader implements CharSequence {
    private final byte[] bytes;
    private volatile String cachedString;

    public DataReader(byte[] bytes) {
        this.bytes = bytes == null ? new byte[0] : bytes;
    }

    public static DataReader ofString(String text) {
        return new DataReader(text == null ? new byte[0] : text.getBytes(StandardCharsets.UTF_8));
    }

    public String asString() {
        String s = cachedString;
        if (s == null) {
            s = new String(bytes, StandardCharsets.UTF_8);
            cachedString = s;
        }
        return s;
    }

    public byte[] asBytes() {
        return bytes.clone();
    }

    public InputStream asInputStream() {
        return new ByteArrayInputStream(bytes);
    }

    public BufferedImage asBufferedImage() throws IOException {
        if (bytes.length == 0) {
            return null;
        }
        try (InputStream in = asInputStream()) {
            return ImageIO.read(in);
        }
    }

    public Font asFont() {
        if (bytes.length == 0) {
            return null;
        }
        try (InputStream in = asInputStream()) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Exception e) {
            try (InputStream in = asInputStream()) {
                return Font.createFont(Font.TYPE1_FONT, in);
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    @Override
    public int length() {
        return asString().length();
    }

    @Override
    public char charAt(int index) {
        return asString().charAt(index);
    }

    @Override
    public CharSequence subSequence(int start, int end) {
        return asString().subSequence(start, end);
    }

    @Override
    public String toString() {
        return asString();
    }
}

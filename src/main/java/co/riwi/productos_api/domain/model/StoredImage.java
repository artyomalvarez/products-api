package co.riwi.productos_api.domain.model;

import java.util.Arrays;
import java.util.Objects;

public final class StoredImage {

    private final byte[] content;
    private final String contentType;

    public StoredImage(byte[] content, String contentType) {
        Objects.requireNonNull(content, "Stored image content cannot be null.");
        Objects.requireNonNull(contentType, "Stored image content type cannot be null.");
        this.content = Arrays.copyOf(content, content.length);
        this.contentType = contentType;
    }

    public byte[] content() {
        return Arrays.copyOf(content, content.length);
    }

    public String contentType() {
        return contentType;
    }

    public long size() {
        return content.length;
    }
}

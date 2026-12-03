package co.riwi.productos_api.domain.model;

import co.riwi.productos_api.domain.exception.InvalidImageException;
import co.riwi.productos_api.domain.exception.InvalidImageException.Reason;
import java.util.Arrays;

public final class ProductImage {

    public static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;

    private final byte[] content;
    private final ImageType type;

    public ProductImage(byte[] content, String declaredContentType) {
        if (content == null || content.length == 0) {
            throw new InvalidImageException(Reason.EMPTY, "Image file cannot be empty.");
        }
        if (content.length > MAX_SIZE_BYTES) {
            throw new InvalidImageException(
                    Reason.SIZE_EXCEEDED,
                    "Image exceeds the maximum allowed size of 5 MB."
            );
        }

        ImageType declaredType = ImageType.fromContentType(declaredContentType)
                .orElseThrow(() -> new InvalidImageException(
                        Reason.UNSUPPORTED_TYPE,
                        "Unsupported image type. Allowed types: JPG, PNG, WebP."
                ));

        ImageType detectedType = ImageType.detectFromMagicBytes(content)
                .orElseThrow(() -> new InvalidImageException(
                        Reason.UNSUPPORTED_TYPE,
                        "Image content does not match a supported format (JPG, PNG, WebP)."
                ));

        if (declaredType != detectedType) {
            throw new InvalidImageException(
                    Reason.UNSUPPORTED_TYPE,
                    "Declared image content type does not match the actual file signature."
            );
        }

        this.content = Arrays.copyOf(content, content.length);
        this.type = detectedType;
    }

    public byte[] content() {
        return Arrays.copyOf(content, content.length);
    }

    public ImageType type() {
        return type;
    }

    public String contentType() {
        return type.contentType();
    }

    public String extension() {
        return type.extension();
    }

    public long size() {
        return content.length;
    }
}

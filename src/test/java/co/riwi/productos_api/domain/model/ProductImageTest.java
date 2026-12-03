package co.riwi.productos_api.domain.model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.riwi.productos_api.domain.exception.InvalidImageException;
import co.riwi.productos_api.domain.exception.InvalidImageException.Reason;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ProductImageTest {

    private static final byte[] VALID_JPEG = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00};
    private static final byte[] VALID_PNG = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00
    };
    private static final byte[] VALID_WEBP = new byte[]{
            0x52, 0x49, 0x46, 0x46, 0x24, 0x00, 0x00, 0x00, 0x57, 0x45, 0x42, 0x50
    };

    @Test
    void shouldAcceptValidJpegPngAndWebpImages() {
        ProductImage jpeg = new ProductImage(VALID_JPEG, "image/jpeg");
        ProductImage png = new ProductImage(VALID_PNG, "image/png");
        ProductImage webp = new ProductImage(VALID_WEBP, "image/webp");

        assertEquals(ImageType.JPEG, jpeg.type());
        assertEquals("jpg", jpeg.extension());
        assertEquals("image/jpeg", jpeg.contentType());

        assertEquals(ImageType.PNG, png.type());
        assertEquals("png", png.extension());

        assertEquals(ImageType.WEBP, webp.type());
        assertEquals("webp", webp.extension());
    }

    @Test
    void shouldProtectInternalBytesAgainstExternalMutation() {
        byte[] source = VALID_PNG.clone();
        ProductImage image = new ProductImage(source, "image/png");

        source[0] = 0x00;
        byte[] returned = image.content();
        returned[0] = 0x00;

        assertArrayEquals(VALID_PNG, image.content());
    }

    @Test
    void shouldRejectNullOrEmptyContent() {
        InvalidImageException nullEx = assertThrows(
                InvalidImageException.class,
                () -> new ProductImage(null, "image/png")
        );
        InvalidImageException emptyEx = assertThrows(
                InvalidImageException.class,
                () -> new ProductImage(new byte[0], "image/png")
        );

        assertEquals(Reason.EMPTY, nullEx.getReason());
        assertEquals(Reason.EMPTY, emptyEx.getReason());
    }

    @Test
    void shouldRejectImagesLargerThanFiveMegabytes() {
        byte[] oversized = new byte[(int) ProductImage.MAX_SIZE_BYTES + 1];
        System.arraycopy(VALID_PNG, 0, oversized, 0, VALID_PNG.length);

        InvalidImageException ex = assertThrows(
                InvalidImageException.class,
                () -> new ProductImage(oversized, "image/png")
        );

        assertEquals(Reason.SIZE_EXCEEDED, ex.getReason());
    }

    @Test
    void shouldAcceptImageAtExactFiveMegabytesLimit() {
        byte[] exactLimit = new byte[(int) ProductImage.MAX_SIZE_BYTES];
        System.arraycopy(VALID_JPEG, 0, exactLimit, 0, VALID_JPEG.length);

        ProductImage image = new ProductImage(exactLimit, "image/jpeg");

        assertEquals(ProductImage.MAX_SIZE_BYTES, image.size());
    }

    @Test
    void shouldRejectUnsupportedDeclaredMimeType() {
        InvalidImageException ex = assertThrows(
                InvalidImageException.class,
                () -> new ProductImage(VALID_PNG, "image/gif")
        );

        assertEquals(Reason.UNSUPPORTED_TYPE, ex.getReason());
    }

    @Test
    void shouldRejectSpoofedFileWithFakeMimeType() {
        byte[] fakeExecutable = "MZnot-really-a-png".getBytes(StandardCharsets.UTF_8);

        InvalidImageException ex = assertThrows(
                InvalidImageException.class,
                () -> new ProductImage(fakeExecutable, "image/png")
        );

        assertEquals(Reason.UNSUPPORTED_TYPE, ex.getReason());
    }

    @Test
    void shouldRejectMismatchedDeclaredTypeAndMagicBytes() {
        InvalidImageException ex = assertThrows(
                InvalidImageException.class,
                () -> new ProductImage(VALID_JPEG, "image/png")
        );

        assertEquals(Reason.UNSUPPORTED_TYPE, ex.getReason());
    }
}

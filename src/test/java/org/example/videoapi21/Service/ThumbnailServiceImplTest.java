package org.example.videoapi21.Service;

import org.example.videoapi21.Exception.InvalidImageFormatException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ThumbnailServiceImplTest {

    private ThumbnailServiceImpl thumbnailService;

    @BeforeEach
    void setUp() {
        thumbnailService = new ThumbnailServiceImpl();
    }

    @Test
    void saveThumbnail_ShouldSaveImageAndReturnPath() throws Exception {
        byte[] imageBytes = createDummyImageBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test-image.png",
                "image/png",
                imageBytes
        );

        String resultPath = thumbnailService.saveThumbnail(file);

        assertNotNull(resultPath);
        assertTrue(resultPath.endsWith(".jpg"), "Path ends with .jpg");
        assertTrue(resultPath.contains("thumbnails"), "Path contains thumbnails folder");

        File createdFile = new File(resultPath);
        assertTrue(createdFile.exists(), "File exists");
        createdFile.delete();
    }

    @Test
    void saveThumbnail_ShouldThrowInvalidImageFormatException_WhenFileIsNotAnImage() {
        byte[] invalidBytes = "Text instead of image".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "fake-image.png",
                "image/png",
                invalidBytes
        );

        InvalidImageFormatException exception = assertThrows(
                InvalidImageFormatException.class,
                () -> thumbnailService.saveThumbnail(file)
        );

        assertEquals("Image file is null", exception.getMessage());
    }

    @Test
    void saveThumbnail_ShouldThrowIOException_WhenInputStreamFails() throws IOException {
        MultipartFile mockFile = mock(MultipartFile.class);
        when(mockFile.getInputStream()).thenThrow(new IOException("Stream read error"));

        assertThrows(
                IOException.class,
                () -> thumbnailService.saveThumbnail(mockFile)
        );
    }



    private byte[] createDummyImageBytes() throws IOException {
        BufferedImage image = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return baos.toByteArray();
    }
}

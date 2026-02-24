package org.example.videoapi21.Service;

import org.example.videoapi21.Exception.FailedToConvertVideo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HlsServiceImplTest {

    private HlsServiceImpl hlsService;
    private File tempInputFile;
    private final String HLS_BASE_DIR = "test_hls_output/";

    @BeforeEach
    void setUp() throws IOException {
        hlsService = new HlsServiceImpl();

        ReflectionTestUtils.setField(hlsService, "ffmpegPath", "/usr/bin/ffmpeg");
        ReflectionTestUtils.setField(hlsService, "hlsBaseDir", HLS_BASE_DIR);

        tempInputFile = File.createTempFile("test_video", ".mp4");
    }

    @AfterEach
    void tearDown() {
        if (tempInputFile.exists()) {
            tempInputFile.delete();
        }

        File outputDir = new File(HLS_BASE_DIR + tempInputFile.getName().replace(".mp4", ""));
        if (outputDir.exists()) {
            for (File file : outputDir.listFiles()) {
                file.delete();
            }
            outputDir.delete();
        }
    }

    @Test
    void convertToHls_ShouldReturnPlaylistPath_WhenFfmpegSucceeds() {
        try (MockedConstruction<ProcessBuilder> mockedBuilder = mockConstruction(ProcessBuilder.class,
                (mock, context) -> {
                    Process processMock = mock(Process.class);
                    when(processMock.waitFor()).thenReturn(0);

                    when(mock.inheritIO()).thenReturn(mock);
                    when(mock.start()).thenReturn(processMock);
                })) {

            String resultPath = hlsService.convertToHls(tempInputFile.getAbsolutePath());

            assertNotNull(resultPath);
            assertTrue(resultPath.endsWith("playlist.m3u8"), "Ścieżka powinna kończyć się plikiem playlist.m3u8");

            assertEquals(1, mockedBuilder.constructed().size());
        }
    }

    @Test
    void convertToHls_ShouldThrowFailedToConvertVideo_WhenInputFileDoesNotExist() {
        String notExistingPath = "notexisting.mp4";

        FailedToConvertVideo exception = assertThrows(
                FailedToConvertVideo.class,
                () -> hlsService.convertToHls(notExistingPath)
        );
        assertTrue(exception.getMessage().contains("Video does not exists"));
    }

    @Test
    void convertToHls_ShouldThrowFailedToConvertVideo_WhenFfmpegFails() {
        try (MockedConstruction<ProcessBuilder> mockedBuilder = mockConstruction(ProcessBuilder.class,
                (mock, context) -> {
                    Process processMock = mock(Process.class);
                    when(processMock.waitFor()).thenReturn(1);
                    when(mock.inheritIO()).thenReturn(mock);
                    when(mock.start()).thenReturn(processMock);
                })) {

            FailedToConvertVideo exception = assertThrows(
                    FailedToConvertVideo.class,
                    () -> hlsService.convertToHls(tempInputFile.getAbsolutePath())
            );
            assertTrue(exception.getMessage().contains("ffmpeg exited with code: 1"));
        }
    }

    @Test
    void convertToHls_ShouldThrowException_WhenProcessIsInterrupted() {
        try (MockedConstruction<ProcessBuilder> mockedBuilder = mockConstruction(ProcessBuilder.class,
                (mock, context) -> {
                    Process processMock = mock(Process.class);
                    when(processMock.waitFor()).thenThrow(new InterruptedException("Interrupted"));
                    when(mock.inheritIO()).thenReturn(mock);
                    when(mock.start()).thenReturn(processMock);
                })) {

            FailedToConvertVideo exception = assertThrows(
                    FailedToConvertVideo.class,
                    () -> hlsService.convertToHls(tempInputFile.getAbsolutePath())
            );
            assertTrue(exception.getMessage().contains("Error during ffmpg exectution"));
        }
    }
}

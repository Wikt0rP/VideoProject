package org.example.videoapi21.Service;


import org.example.videoapi21.Exception.VideoNotFoundException;
import org.example.videoapi21.util.TestFileUtils;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class VideoStorageServiceImplTest {

    private static final Path BASE =  Paths.get("src/test/java/org/example/videoapi21/testFiles");
    private Path videoDir;
    private Path hlsDir;

    private VideoStorageServiceImpl service;


    @BeforeAll
    static void initBase() throws IOException{
        Files.createDirectories(BASE);
    }

    @BeforeEach
    void setup() throws IOException {
        videoDir = BASE.resolve("videos");
        hlsDir = BASE.resolve("hls");

        TestFileUtils.deleteDirectory(videoDir);
        TestFileUtils.deleteDirectory(hlsDir);
        TestFileUtils.deleteDirectory(BASE.resolve("other"));

        Files.createDirectories(videoDir);
        Files.createDirectories(hlsDir);

        service = new VideoStorageServiceImpl(videoDir.toString(), hlsDir.toString());
    }


    @Test
    void saveVideo_saveCorrectly() throws IOException {
        byte[] content = "test".getBytes();
        MultipartFile file = new MockMultipartFile("file", "video.mp4", "video/mp4", content);
        UUID uuid = UUID.randomUUID();

        String savedPath = service.saveVideo(file, uuid);
        Path expected = videoDir.resolve(uuid + ".mp4");

        assertTrue(Files.exists(expected));
        assertEquals(expected.toAbsolutePath().toString(), savedPath);
    }

    @Test
    void getVideoHlsDirectory_throwsForNullOrEmpty(){
        assertThrows(VideoNotFoundException.class, () -> service.getVideoHlsDirectory(null));

        assertThrows(VideoNotFoundException.class, () -> service.getVideoHlsDirectory(" "));

        assertThrows(VideoNotFoundException.class, () -> service.getVideoHlsDirectory(""));
    }

    @Test
    void getVideoHlsDirectory_throwsWhenFileDoesNotExist(){
        Path fake = hlsDir.resolve("s/playlist.m3u8");
        assertThrows(VideoNotFoundException.class, () -> service.getVideoHlsDirectory(fake.toString()));
    }

    @Test
    void getVideoHlsDirectory_returnsCorrectFolder() throws IOException{
        Path folder = hlsDir.resolve("video123");
        Files.createDirectories(folder);

        Path playlist = folder.resolve("playlist.m3u8");
        Files.createFile(playlist);

        Path result = service.getVideoHlsDirectory(playlist.toString());

        assertEquals(folder.normalize(), result.normalize());
    }

    @Test
    void deleteVideoHlsDirectory_deletesAllFiles() throws IOException {
        Path folder = hlsDir.resolve("VideoUUIDFoldername");
        Path sub = folder.resolve("sub");
        Files.createDirectories(sub);

        Path file = sub.resolve("file.txt");
        Files.write(file, "abc".getBytes());

        Path playlist = folder.resolve("playlist.m3u8");
        Files.write(playlist, "playlist".getBytes());

        service.deleteVideoHlsDirectory(playlist.toString());
        assertFalse(Files.exists(folder));
    }

    @Test
    void deleteVideoHlsDirectory_throwsWhenOutsideHlsDir() throws IOException {
        Path other = BASE.resolve("other");
        Files.createDirectories(other);

        Path folder = other.resolve("vid");
        Files.createDirectories(folder);

        Path playlist = folder.resolve("playlist.m3u8");
        Files.createFile(playlist);

        assertThrows(VideoNotFoundException.class, () -> service.deleteVideoHlsDirectory(playlist.toString()));
    }

    @Test
    void saveVideo_overwritesExistingFile() throws IOException {
        UUID uuid = UUID.randomUUID();
        Path target = videoDir.resolve(uuid + ".mp4");

        Files.write(target, "old".getBytes());

        MultipartFile file = new MockMultipartFile("file", "video.mp4", "video/mp4", "new".getBytes());

        service.saveVideo(file, uuid);

        String content = Files.readString(target);
        assertEquals("new", content);
    }

    @Test
    void saveVideo_throwsIOException_whenDirectoryDoesNotExist() {
        service = new VideoStorageServiceImpl("Z:/this/path/does/not/exist", hlsDir.toString());

        MultipartFile file = new MockMultipartFile("file", "video.mp4", "video/mp4", "x".getBytes());

        assertThrows(IOException.class, () -> service.saveVideo(file, UUID.randomUUID()));
    }

    @Test
    void deleteVideoHlsDirectory_deletesEmptyFolder() throws IOException {
        Path folder = hlsDir.resolve("emptyVideo");
        Files.createDirectories(folder);

        Path playlist = folder.resolve("playlist.m3u8");
        Files.createFile(playlist);

        service.deleteVideoHlsDirectory(playlist.toString());

        assertFalse(Files.exists(folder));
    }

    @Test
    void getVideoHlsDirectory_throwsWhenPlaylistHasNoParent() throws IOException {
        Path playlist = BASE.resolve("playlist.m3u8");
        Files.createFile(playlist);

        assertThrows(VideoNotFoundException.class, () -> service.getVideoHlsDirectory(playlist.toString()));
    }

}

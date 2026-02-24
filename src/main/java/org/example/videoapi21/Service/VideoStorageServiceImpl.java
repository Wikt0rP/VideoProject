package org.example.videoapi21.Service;

import jakarta.annotation.PostConstruct;
import org.example.videoapi21.Exception.FailedToRemoveFile;
import org.example.videoapi21.Exception.VideoNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.UUID;

@Service
public class VideoStorageServiceImpl implements VideoStorageService{

    private final Path videoDir;
    private final Path hlsDir;

    public VideoStorageServiceImpl(
            @Value("${video.dir}") String videoDirStr,
            @Value("${video.hls.dir}") String hlsDirStr) {
        this.videoDir = Paths.get(videoDirStr).toAbsolutePath().normalize();
        this.hlsDir = Paths.get(hlsDirStr).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() throws IOException {
        Files.createDirectories(videoDir);
        Files.createDirectories(hlsDir);
    }

    @Override
    public String saveVideo(MultipartFile file, UUID uuid) throws IOException {
        String fileName = uuid +".mp4";
        Path path = videoDir.resolve(fileName);

        Files.copy(file.getInputStream(), path, StandardCopyOption.REPLACE_EXISTING);
        return path.toAbsolutePath().toString();
    }

    @Override
    public void deleteVideoHlsDirectory(String videoPath) throws IOException, VideoNotFoundException,  FailedToRemoveFile{
        Path directory = getVideoHlsDirectory(videoPath);

        try (var walk = Files.walk(directory)) {
            var pathsToDelete = walk.sorted(Comparator.reverseOrder()).toList();
            for (Path p : pathsToDelete) {
                deleteFile(p.toFile());
            }
        }
    }

    private static void deleteFile(File path) throws FailedToRemoveFile{
        try {
            Files.delete(path.toPath());
        } catch (IOException e) {
            throw new FailedToRemoveFile("Failed to delete: " + path, e);
        }
    }

    @Override
    public Path getVideoHlsDirectory(String videoPath) throws VideoNotFoundException{
        if(videoPath == null || videoPath.isBlank()){
            throw new VideoNotFoundException("Video path is empty / null");
        }

        Path playlist = Paths.get(videoPath).toAbsolutePath().normalize();
        if(!Files.exists(playlist)){
            throw new VideoNotFoundException("Video file does not exist: " + videoPath);
        }

        Path hlsFolder = playlist.getParent();
        if (hlsFolder == null) {
            throw new VideoNotFoundException("Invalid path structure for: " + videoPath);
        }

        Path hlsParent = hlsFolder.getParent();
        if (hlsParent == null || !hlsParent.normalize().equals(this.hlsDir)) {
            throw new VideoNotFoundException("Parent directory is not " + this.hlsDir);
        }
        return hlsFolder;
    }
}

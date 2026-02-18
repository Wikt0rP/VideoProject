package org.example.videoapi21.Service;

import org.example.videoapi21.Exception.FailedToRemoveFile;
import org.example.videoapi21.Exception.VideoNotFoundException;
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
    private static final Path VIDEO_DIR = Paths.get("videos");
    private static final Path HLS_FILES = Paths.get("hls_output/videos/");

    @Override
    public String saveVideo(MultipartFile file, UUID uuid) throws IOException {
        String fileName = uuid +".mp4";
        Path path = VIDEO_DIR.resolve(fileName);

        Files.copy(file.getInputStream(), path, StandardCopyOption.REPLACE_EXISTING);
        return path.toAbsolutePath().toString();
    }

    @Override
    public void deleteVideoHlsDirectory(String videoPath) throws IOException, VideoNotFoundException,  FailedToRemoveFile{
        Path directory = getVideoHlsDirectory(videoPath);

        try(var walk = Files.walk(directory)){
            walk.sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(VideoStorageServiceImpl::deleteFile);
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

        Path playlist = Paths.get(videoPath);
        if(!Files.exists(playlist)){
            throw new VideoNotFoundException("Video file does not exist: " + videoPath);
        }

        Path hlsFolder = playlist.getParent();

        Path hlsParent = hlsFolder.getParent();
        if(hlsParent == null || !hlsParent.normalize().equals(HLS_FILES.normalize())){
            throw new VideoNotFoundException("Parent directory is not %s" + HLS_FILES);
        }
        return hlsFolder;
    }
}

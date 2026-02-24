package org.example.videoapi21.Service;

import org.example.videoapi21.Exception.FailedToRemoveFile;
import org.example.videoapi21.Exception.VideoNotFoundException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;

public interface VideoStorageService {
    String saveVideo(MultipartFile file, UUID uuid) throws IOException;

    void deleteVideoHlsDirectory(String videoPath) throws IOException, VideoNotFoundException,  FailedToRemoveFile;

    Path getVideoHlsDirectory(String videoPath)throws VideoNotFoundException;
}

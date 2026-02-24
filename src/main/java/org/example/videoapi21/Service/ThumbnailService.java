package org.example.videoapi21.Service;

import org.example.videoapi21.Exception.CouldNotSaveFileException;
import org.example.videoapi21.Exception.InvalidImageFormatException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface ThumbnailService {
    String saveThumbnail(MultipartFile file) throws InvalidImageFormatException, IOException;
}

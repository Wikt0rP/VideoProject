package org.example.videoapi21.Service;

import org.example.videoapi21.Exception.FailedToConvertVideo;

import java.io.FileNotFoundException;

public interface HlsService {
    String convertToHls(String inputPath);
}

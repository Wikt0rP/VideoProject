package org.example.videoapi21.Exception;

public class FailedToConvertVideo extends RuntimeException {
    public FailedToConvertVideo(String message){super(message);}
    public FailedToConvertVideo(String message, Exception e) {
        super(message, e);
    }
}

package org.example.videoapi21.Exception;

public class FailedToRemoveFile extends RuntimeException {
    public FailedToRemoveFile(String message) {
        super(message);
    }

    public FailedToRemoveFile(String message, Throwable cause){
        super(message, cause);
    }
}

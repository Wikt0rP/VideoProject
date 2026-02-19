package org.example.videoapi21.Kafka;

import org.example.videoapi21.Exception.FailedToConvertVideo;
import org.example.videoapi21.Service.HlsService;
import org.example.videoapi21.Service.VideoService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Paths;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class VideoConsumer {

    private final HlsService hlsService;
    private final VideoService videoService;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    public VideoConsumer(HlsService hlsService, VideoService videoService) {
        this.hlsService = hlsService;
        this.videoService = videoService;
    }

    @KafkaListener(
            topics = "video-tasks",
            groupId = "video-processing-group",
            concurrency = "4"
    )
    public void consume(String message) {
//        executor.submit(() -> processMessage(message));
        executor.submit(() -> {
            try {
                processMessage(message);
            } catch (Exception e) {
                System.err.println("Błąd przetwarzania wideo: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    private void processMessage(String message){
        try {
            String[] parts = message.split("\\|");
            int taskId = Integer.parseInt(parts[0]);
            File file = Paths.get(parts[1]).toFile();
            Long videoId = Long.parseLong(parts[2]);

            if (!file.exists()) {
                throw new FailedToConvertVideo("Input file does not exist: "+ file.getAbsolutePath());
            }

//            System.out.println("▶️ Mp4 to HLS conversion started  : " + taskId);
            String resultPath = hlsService.convertToHls(file.getAbsolutePath());

//            System.out.println("✅ Successfully converted to HLS: " + taskId);
            videoService.setVideoPath(videoId, resultPath);

        } catch (FailedToConvertVideo e){
            throw e;
        } catch (Exception e){
            throw new FailedToConvertVideo("Unexpected error while processing Kafka message", e);
        }
    }
}



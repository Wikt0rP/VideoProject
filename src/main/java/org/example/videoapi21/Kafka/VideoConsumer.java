package org.example.videoapi21.Kafka;

import org.example.videoapi21.Exception.UnableToSetResourcePath;
import org.example.videoapi21.Service.VideoServiceImplOld;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Paths;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class VideoConsumer {

    private final VideoServiceImplOld videoServiceImplOld;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    public VideoConsumer(VideoServiceImplOld videoServiceImplOld) {
        this.videoServiceImplOld = videoServiceImplOld;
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

    private void processMessage(String message) throws UnableToSetResourcePath {
        try {
            String[] parts = message.split("\\|");
            int taskId = Integer.parseInt(parts[0]);
            File file = Paths.get(parts[1]).toFile();
            Long videoId = Long.parseLong(parts[2]);


            if (!file.exists()) {
                System.err.println("File does not Exist: " + file.getAbsolutePath());
                return;
            }

            System.out.println("▶️ Mp4 to HLS conversion started  : " + taskId);
            String resultPath = videoServiceImplOld.convertToHls(file.getAbsolutePath());
            System.out.println("✅ Successfully converted to HLS: " + taskId);
            if(!resultPath.isEmpty()){
                videoServiceImplOld.setVideoPath(videoId, resultPath);
            }else{
                throw new UnableToSetResourcePath("Resource not found");
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}



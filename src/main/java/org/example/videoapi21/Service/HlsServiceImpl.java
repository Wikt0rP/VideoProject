package org.example.videoapi21.Service;

import org.example.videoapi21.Exception.FailedToConvertVideo;
import org.example.videoapi21.Exception.VideoNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

@Service
public class HlsServiceImpl implements HlsService{
    @Value("${ffmpeg.path}")
    private String ffmpegPath;

    @Value("${video.hls.dir}")
    private String hlsBaseDir;


    @Override
    public String convertToHls(String inputPath){
        File source = new File(inputPath);
        if(!source.exists()){
            throw new FailedToConvertVideo("Video does not exists: " + inputPath);
        }

        String baseName = source.getName().replace(".mp4", "");
        File outputDir = new File(hlsBaseDir + baseName);
        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }

        String playlistPath = outputDir + "/playlist.m3u8";
        String[] command = getFfmpegString(outputDir, source, playlistPath);


        try{
            Process process = new ProcessBuilder(command)
                    .inheritIO()
                    .start();

            int exitCode = process.waitFor();
            if(exitCode != 0) {
                throw new FailedToConvertVideo("ffmpeg exited with code: " + exitCode);
            }

            return playlistPath;

        } catch (InterruptedException | IOException e) {
            throw new FailedToConvertVideo("Error during ffmpg exectution", e);
        }


    }

    private String[] getFfmpegString(File outputDir, File source, String playlistPath) {
        String segmentPattern = outputDir.getAbsolutePath() + File.separator + "segment%d.ts";

        return new String[] {
                ffmpegPath,
                "-i", source.getAbsolutePath(),

                "-c:v", "h264_nvenc", // kodek wideo
                "-preset", "p1", // preset kompresji
                "-b:v", "9M", // bitrate
                // "-s", "3440x1440", // rozdzielczość: 3440x1440
                // "-r", "60", // liczba klatek na sekundę: 60 fps

                "-c:a", "aac", // kodek audio: AAC
                "-b:a", "128k",
                "-ar", "44100",
                "-ac", "2", // liczba kanałów: stereo

                "-f", "hls", // format wyjściowy: HLS
                "-hls_time", "6", // długość segmentu w sekundach
                "-hls_list_size", "0", // pełna lista segmentów
                "-hls_segment_filename", segmentPattern, // wzorzec nazw segmentów
                playlistPath // ścieżka do playlisty .m3u8
        };
    }
}

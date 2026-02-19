package org.example.videoapi21.Service;

import jakarta.servlet.http.HttpServletRequest;
import org.apache.kafka.common.errors.ResourceNotFoundException;
import org.example.videoapi21.Component.UserComponent;
import org.example.videoapi21.Entity.AppUser;
import org.example.videoapi21.Entity.Video;
import org.example.videoapi21.Exception.FailedToRemoveFile;
import org.example.videoapi21.Exception.UnableToSetResourcePath;
import org.example.videoapi21.Exception.UserNotFoundException;
import org.example.videoapi21.Exception.VideoNotFoundException;
import org.example.videoapi21.Kafka.VideoProducer;
import org.example.videoapi21.Repository.VideoRepository;
import org.example.videoapi21.Request.CreateVidoeEntityRequest;
import org.example.videoapi21.Request.VideoUpdateRequest;
import org.example.videoapi21.Response.DeleteVideoResponse;
import org.example.videoapi21.Response.ThumbnailUpdateResponse;
import org.example.videoapi21.Response.VideoCreateResponse;
import org.example.videoapi21.Response.VideoUpdateDataResponse;
import org.springframework.core.io.FileSystemResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.UUID;


@Service
public class VideoService {
    private final VideoRepository videoRepository;
    private final UserComponent userComponent;
    private final ThumbnailService thumbnailService;
    private final VideoStorageService videoStorageService;
    private final VideoProducer videoProducer;

    public VideoService(VideoRepository videoRepository,
                        UserComponent userComponent,
                        ThumbnailService thumbnailService,
                        VideoStorageService videoStorageService,
                        HlsService hlsService,
                        VideoProducer videoProducer) {

        this.videoRepository = videoRepository;
        this.userComponent = userComponent;
        this.thumbnailService = thumbnailService;
        this.videoStorageService = videoStorageService;
        this.videoProducer = videoProducer;
    }

    public ResponseEntity<VideoCreateResponse> createVideoWithFilesUpload(
            MultipartFile fileVideo,
            MultipartFile fileThumbnail,
            CreateVidoeEntityRequest request,
            HttpServletRequest httpRequest
    ) throws IOException {

        AppUser user = userComponent.getUserFromRequest(httpRequest);
        Video video = new Video(request.title(), request.description(), user);
        videoRepository.save(video);

        String mp4Path = videoStorageService.saveVideo(fileVideo, video.getUuid());
        String thumbnailPath = thumbnailService.saveThumbnail(fileThumbnail);
        video.setThumbnailPath(thumbnailPath);
        video.setVideoPath(mp4Path);

        videoRepository.save(video);
        videoProducer.sendVideoTask(mp4Path, video.getId());

        return ResponseEntity.ok(new VideoCreateResponse(video.getTitle(), video.getDescription()));
    }


    public ResponseEntity<FileSystemResource> getVideoFromUUID(UUID uuid)
            throws VideoNotFoundException {
        Video video = videoRepository.findVideoByUuid(uuid)
                .orElseThrow(() -> new VideoNotFoundException("Video could not be found by uuid"));

        FileSystemResource videoResource = new FileSystemResource(video.getVideoPath());
        if (!videoResource.exists() || !videoResource.isReadable()) {
            throw new ResourceNotFoundException("Video path might not exist");
        }
        return ResponseEntity.ok(videoResource);
    }

    public ResponseEntity<FileSystemResource> getThumbnailFromUUID(UUID uuid){
        Video video = videoRepository.findVideoByUuid(uuid)
                .orElseThrow(() -> new VideoNotFoundException("Video could not be found by uuid"));
        FileSystemResource thumbnailFile = new FileSystemResource(video.getThumbnailPath());
        if(!thumbnailFile.exists() || !thumbnailFile.isReadable()){
            throw new ResourceNotFoundException("Thumbnail path might not exist");
        }
        return ResponseEntity.ok(thumbnailFile);
    }

    public ResponseEntity<FileSystemResource> getSegmentFile(UUID uuid, String segmentName) {
        Video video = videoRepository.findVideoByUuid(uuid)
                .orElseThrow(() -> new VideoNotFoundException("Video not found"));

        Path playlistPath = Paths.get(video.getVideoPath());
        Path videoDir = playlistPath.getParent();
        Path segmentPath = videoDir.resolve(segmentName + ".ts");

        FileSystemResource resource = new FileSystemResource(segmentPath);
        if (!resource.exists() || !resource.isReadable()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("video/MP2T"))
                .body(resource);
    }

    public ResponseEntity<Page<Video>> getRecentVideos(Pageable pageable) {
        return ResponseEntity.ok(videoRepository.findAllWithValidPath(pageable));
    }

    public ResponseEntity<Page<Video>> getMyVideos(Pageable pageable, HttpServletRequest request) throws UserNotFoundException {
        AppUser appUser = userComponent.getUserFromRequest(request);
        return ResponseEntity.ok(videoRepository.findVideosByAuthor(appUser, pageable));
    }

    public ResponseEntity<?> updateVideoData(UUID uuid, VideoUpdateRequest videoUpdateRequest, HttpServletRequest request)
            throws ResourceNotFoundException, AccessDeniedException {
        Video video = getVideoFromUUIDIfUserIsAuthor(request, uuid);

        videoUpdateRequest.description().ifPresent(video::setDescription);
        videoUpdateRequest.title().ifPresent(video::setTitle);
        videoRepository.save(video);

        return ResponseEntity.ok().body(new VideoUpdateDataResponse(uuid.toString(), video.getTitle(), video.getDescription()));
    }

    public ResponseEntity<DeleteVideoResponse> deleteVideoByUUID(UUID videoUUID, HttpServletRequest request) throws IOException {

        Video video = getVideoFromUUIDIfUserIsAuthor(request, videoUUID);
        videoStorageService.deleteVideoHlsDirectory(video.getVideoPath());

        String title = video.getTitle();
        videoRepository.delete(video);

        return ResponseEntity.ok(
                new DeleteVideoResponse(videoUUID.toString(), title)
        );
    }

    public ResponseEntity<ThumbnailUpdateResponse> handleThumbnailUpdate(MultipartFile thumbnailFile, UUID videoUuid, HttpServletRequest request) throws IOException {
        Video video = getVideoFromUUIDIfUserIsAuthor(request, videoUuid);
        Files.deleteIfExists(Paths.get(video.getThumbnailPath()));

        String thumbnailPath = thumbnailService.saveThumbnail(thumbnailFile);
        video.setThumbnailPath(thumbnailPath);
        videoRepository.save(video);
        return ResponseEntity.ok(new ThumbnailUpdateResponse(video.getTitle(), video.getUuid()));
    }

    public void setVideoPath(Long videoID, String vidoPath) throws UnableToSetResourcePath {
        Optional<Video> video = videoRepository.findVideoById(videoID);
        if (video.isPresent()) {
            Video videoEntity = video.get();
            videoEntity.setVideoPath(vidoPath);
            videoRepository.save(videoEntity);
        } else {
            throw new UnableToSetResourcePath("Video could not be found by id, path to resources not set");
        }
    }

    private Video getVideoFromUUIDIfUserIsAuthor(HttpServletRequest request, UUID requestUuid) {
        AppUser appUser = userComponent.getUserFromRequest(request);
        Video video = videoRepository.findVideoByUuid(requestUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Video Not Found"));

        if (!appUser.getId().equals(video.getAuthor().getId())) {
            throw new AccessDeniedException("Access Denied");
        }
        return video;
    }
}
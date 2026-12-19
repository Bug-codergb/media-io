package com.fileioVideoSlice;

import com.fileioVideoSlice.dao.VideoTranscodeTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Service
public class VideoTranscodingService {

    private static final Logger log = LoggerFactory.getLogger(VideoTranscodingService.class);
    private static final Pattern RESOLUTION_PATTERN = Pattern.compile("([1-9][0-9]{1,3})p");
    private static final long FFMPEG_TIMEOUT_HOURS = 6;

    private final S3Client s3Client;
    private final String ffmpegExecutable;

    public VideoTranscodingService(
            S3Client s3Client,
            @Value("${ffmpeg.executable:ffmpeg}") String ffmpegExecutable) {
        this.s3Client = s3Client;
        this.ffmpegExecutable = ffmpegExecutable;
    }

    public void transcode(VideoTranscodeTask task) throws IOException, InterruptedException {
        validateTask(task);

        Map<Integer, String> renditions = parseResolutions(task.getResolutionList());
        Path workDirectory = Files.createTempDirectory("video-transcode-");
        try {
            Path inputFile = workDirectory.resolve("input");
            s3Client.getObject(
                    GetObjectRequest.builder()
                            .bucket(task.getSourceBucket())
                            .key(task.getSourceKey())
                            .build(),
                    ResponseTransformer.toFile(inputFile));

            ensureBucketExists(task.getTargetBucket());
            String outputPrefix = outputPrefix(task.getSourceKey());
            List<String> masterEntries = new ArrayList<>();

            for (Map.Entry<Integer, String> rendition : renditions.entrySet()) {
                int height = rendition.getKey();
                Path renditionDirectory = Files.createDirectory(workDirectory.resolve(height + "p"));
                Path playlist = renditionDirectory.resolve("index.m3u8");
                Path segmentPattern = renditionDirectory.resolve("segment_%05d.ts");
                long videoBitrate = (long) height * height * 5;

                runFfmpeg(inputFile, playlist, segmentPattern, height, videoBitrate);

                String renditionPrefix = outputPrefix + height + "p/";
                uploadRendition(renditionDirectory, task.getTargetBucket(), renditionPrefix);
                masterEntries.add("#EXT-X-STREAM-INF:BANDWIDTH=" + (videoBitrate + 128_000)
                        + "\n" + height + "p/index.m3u8\n");
            }

            String masterPlaylist = "#EXTM3U\n#EXT-X-VERSION:3\n"
                    + String.join("", masterEntries);
            Path masterFile = workDirectory.resolve("master.m3u8");
            Files.writeString(masterFile, masterPlaylist, StandardCharsets.UTF_8);
            uploadFile(masterFile, task.getTargetBucket(), outputPrefix + "master.m3u8",
                    "application/vnd.apple.mpegurl");
            log.info("Transcoded task {} to s3://{}/{}",
                    task.getTaskId(), task.getTargetBucket(), outputPrefix + "master.m3u8");
        } finally {
            deleteRecursively(workDirectory);
        }
    }

    private void runFfmpeg(
            Path inputFile,
            Path playlist,
            Path segmentPattern,
            int height,
            long videoBitrate) throws IOException, InterruptedException {
        List<String> command = List.of(
                ffmpegExecutable,
                "-y",
                "-hide_banner",
                "-stats",
                "-stats_period", "1",
                "-i", inputFile.toString(),
                "-map", "0:v:0",
                "-map", "0:a:0?",
                "-vf", "scale=-2:" + height,
                "-c:v", "libx264",
                "-preset", "veryfast",
                "-b:v", Long.toString(videoBitrate),
                "-maxrate", Long.toString(videoBitrate),
                "-bufsize", Long.toString(videoBitrate * 2),
                "-c:a", "aac",
                "-b:a", "128k",
                "-f", "hls",
                "-hls_time", "30",
                "-hls_playlist_type", "vod",
                "-hls_segment_filename", segmentPattern.toString(),
                playlist.toString());

        Process process = new ProcessBuilder(command).inheritIO().start();

        try {
            if (!process.waitFor(FFMPEG_TIMEOUT_HOURS, TimeUnit.HOURS)) {
                process.destroyForcibly();
                process.waitFor();
                throw new IOException("FFmpeg timed out after " + FFMPEG_TIMEOUT_HOURS + " hours");
            }
        } catch (InterruptedException exception) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw exception;
        }
        if (process.exitValue() != 0) {
            throw new IOException("FFmpeg failed with exit code " + process.exitValue());
        }
    }

    private void ensureBucketExists(String bucket) {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
        } catch (S3Exception exception) {
            if (exception.statusCode() != 404) {
                throw exception;
            }
            try {
                s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            } catch (S3Exception createException) {
                if (!"BucketAlreadyOwnedByYou".equals(createException.awsErrorDetails() == null
                        ? null : createException.awsErrorDetails().errorCode())) {
                    throw createException;
                }
            }
        }
    }

    private void uploadRendition(Path directory, String bucket, String prefix) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.filter(Files::isRegularFile)
                    .sorted((first, second) -> Boolean.compare(
                            first.getFileName().toString().endsWith(".m3u8"),
                            second.getFileName().toString().endsWith(".m3u8")))
                    .toList()) {
                String contentType = file.getFileName().toString().endsWith(".m3u8")
                        ? "application/vnd.apple.mpegurl"
                        : "video/mp2t";
                uploadFile(file, bucket, prefix + file.getFileName(), contentType);
            }
        }
    }

    private void uploadFile(Path file, String bucket, String key, String contentType) {
        System.out.println(key);
        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(key)
                        .contentType(contentType)
                        .build(),
                RequestBody.fromFile(file));
    }

    private Map<Integer, String> parseResolutions(List<String> resolutions) {
        if (resolutions == null || resolutions.isEmpty()) {
            throw new IllegalArgumentException("resolutionList must contain at least one resolution");
        }
        Map<Integer, String> result = new LinkedHashMap<>();
        for (String resolution : resolutions) {
            Matcher matcher = resolution == null ? null : RESOLUTION_PATTERN.matcher(resolution);
            if (matcher == null || !matcher.matches()) {
                throw new IllegalArgumentException("Invalid resolution: " + resolution);
            }
            int height = Integer.parseInt(matcher.group(1));
            if (height % 2 != 0) {
                throw new IllegalArgumentException("Resolution height must be even: " + resolution);
            }
            result.putIfAbsent(height, resolution);
        }
        return result;
    }

    private String outputPrefix(String sourceKey) {
        int slash = sourceKey.lastIndexOf('/');
        int extension = sourceKey.lastIndexOf('.');
        String baseKey = extension > slash ? sourceKey.substring(0, extension) : sourceKey;
        return "hls/" + baseKey + "/";
    }

    private void validateTask(VideoTranscodeTask task) {
        if (task == null
                || isBlank(task.getSourceBucket())
                || isBlank(task.getSourceKey())
                || isBlank(task.getTargetBucket())) {
            throw new IllegalArgumentException("Task must include sourceBucket, sourceKey and targetBucket");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private void deleteRecursively(Path directory) throws IOException {
        try (Stream<Path> paths = Files.walk(directory)) {
            for (Path path : paths.sorted((first, second) -> second.compareTo(first)).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }
}

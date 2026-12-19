package com.fileioserver.video.controller;

import com.fileioserver.common.result.Result;
import com.fileioserver.rabbit.RabbitConfig;
import com.fileioserver.video.dao.VideoTranscodeTask;
import com.fileioserver.video.entity.Video;
import com.fileioserver.video.service.VideoService;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.PostMapping;

@RestController
@RequestMapping("/video")
public class VideoController {

    private final VideoService videoService;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    public VideoController(VideoService videoService) {
        this.videoService = videoService;
    }

    @GetMapping("/list")
    public Result<List<Video>> listAll() {
        List<Video> list = videoService.listAllVideo();
        for (Video l : list) {
            System.out.println(l.getName());
        }

        return Result.success(list, null, null);
    }

    @PostMapping("/notify/{bucket}/{*key}")
    public Result<Object> notifyVideo(@PathVariable String bucket, @PathVariable String key) {


        String bucketSourceKey = key.replaceFirst("^/+", "");

        System.out.println(bucket);
        System.out.println(bucketSourceKey);

        VideoTranscodeTask task = new VideoTranscodeTask();
        task.setTaskId(UUID.randomUUID().toString());
        task.setSourceBucket(bucket);
        task.setSourceKey(bucketSourceKey);
        task.setTargetBucket("video-hls");
        task.setResolutionList(List.of("720p", "480p"));

        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, task);

        return Result.success(null, "ok", null);
    }

}
package com.fileioserver.video.controller;

import com.fileioserver.common.result.Result;
import com.fileioserver.video.entity.Video;
import com.fileioserver.video.service.VideoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/video")
public class VideoController {

    private final VideoService videoService;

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
}
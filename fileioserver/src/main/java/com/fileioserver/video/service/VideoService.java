package com.fileioserver.video.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;

import com.fileioserver.video.entity.Video;
import java.util.List;

public interface VideoService extends IService<Video> {
    List<Video> listAllVideo();
}

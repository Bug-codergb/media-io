package com.fileioserver.video.impl;
import com.baomidou.mybatisplus.spring.service.IService;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;

import com.fileioserver.video.entity.Video;
import com.fileioserver.video.mapper.VideoMapper;
import com.fileioserver.video.service.VideoService;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class VideoServiceImpl extends ServiceImpl<VideoMapper, Video> implements VideoService {

    @Override
    public List<Video> listAllVideo() {
        return this.list();
    }
}
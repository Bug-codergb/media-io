package com.fileioserver.video.dao;

import java.util.List;

import lombok.Data;

@Data
public class VideoTranscodeTask {
  private String taskId;
  private String sourceBucket;
  private String sourceKey;
  private String targetBucket;
  private List<String> resolutionList; // 1080p,720p,480p
}
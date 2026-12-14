package com.fileioserver.minio.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class MinioPageResult {
  private List<MinioFile> records = new ArrayList<>();
  private String nextContinuationToken; // 下一页的游标
  private Boolean hasMore; // 是否还有更多数据
  private Integer pageSize; // 每页大小
}
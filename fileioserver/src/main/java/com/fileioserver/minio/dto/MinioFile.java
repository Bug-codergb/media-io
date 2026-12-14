package com.fileioserver.minio.dto;

import lombok.Data;

@Data
public class MinioFile {
  private String name; // 文件或文件夹名称
  private String path; // 完整路径（对象名）
  private Long size; // 文件大小（文件夹为 null 或 0）
  private String lastModified;// 最后修改时间
  private Boolean isDir; // 是否为目录
}

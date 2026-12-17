package com.fileioserver.minio.dto;

import lombok.Data;

@Data
public class Folder {
    private String bucket;
    private String folderName;
}

package com.fileioserver.minio.service;

import com.fileioserver.minio.dto.MinioFile;
import com.fileioserver.minio.dto.MinioPageResult;
import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.Result;
import io.minio.messages.Item;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class MinioObjectService {
  private final MinioClient minioClient;
  private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  public MinioObjectService(MinioClient minioClient) {
    this.minioClient = minioClient;
  }

  /**
   * 分页获取桶下的文件和文件夹（非递归，类似文件夹视图）
   *
   * @param bucket            桶名
   * @param prefix            当前目录路径（如 "images/2023/"，根目录传 "" 或 null）
   * @param pageSize          每页数量
   * @param continuationToken 分页游标（第一页传 null）
   */
  public MinioPageResult listObjects(String bucket, String prefix, Integer pageSize, String continuationToken)
      throws Exception {
    if (prefix == null)
      prefix = "";
    if (pageSize == null || pageSize <= 0)
      pageSize = 20;

    // 1. 构建查询参数
    ListObjectsArgs.Builder builder = ListObjectsArgs.builder()
        .bucket(bucket)
        .prefix(prefix)
        .delimiter("/") // 关键：只查当前层级，子目录会作为 CommonPrefixes 返回
        .maxKeys(pageSize) // 设置每页大小
        .useUrlEncodingType(false);

    // 如果有游标，则设置游标
    if (continuationToken != null && !continuationToken.isEmpty()) {
      builder.continuationToken(continuationToken);
    }

    // 2. 执行查询
    Iterable<Result<Item>> results = minioClient.listObjects(builder.build());

    MinioPageResult pageResult = new MinioPageResult();
    pageResult.setPageSize(pageSize);
    List<MinioFile> records = new ArrayList<>();

    // 3. 遍历结果
    for (Result<Item> result : results) {
      Item item = result.get();
      MinioFile fileItem = new MinioFile();

      if (item.isDir()) {
        // 这是一个子文件夹 (CommonPrefixes)
        String dirPath = item.objectName();
        fileItem.setPath(dirPath);
        // 截取最后一段作为文件夹名
        fileItem.setName(dirPath.substring(prefix.length(), dirPath.length() - 1));
        fileItem.setIsDir(true);
        fileItem.setSize(0L);
      } else {
        // 这是一个文件
        fileItem.setPath(item.objectName());
        fileItem.setName(item.objectName().substring(prefix.length()));
        fileItem.setIsDir(false);
        fileItem.setSize(item.size());
        if (item.lastModified() != null) {
          fileItem.setLastModified(item.lastModified().toInstant().atZone(ZoneId.systemDefault()).format(FORMATTER));
        }
      }
      records.add(fileItem);
    }

    // 4. 处理分页状态
    // 注意：MinIO SDK 的 Iterable 需要强转才能拿到 continuationToken
    // 由于 Java 泛型擦除，这里通过反射或特定 SDK 版本的方法获取
    // 在 minio 8.x 中，可以通过内部类获取，或者我们简单判断：如果返回数量等于 pageSize，则可能还有下一页

    if (records.size() == pageSize) {
      pageResult.setHasMore(true);
      // 获取下一页的 token (取最后一个元素的 name 作为 marker，或者通过 SDK 内部获取)
      // 为了兼容标准 SDK，这里使用最后一个对象的 name 作为下一页的起点
      String lastKey = records.get(records.size() - 1).getPath();
      pageResult.setNextContinuationToken(lastKey);
    } else {
      pageResult.setHasMore(false);
      pageResult.setNextContinuationToken(null);
    }

    pageResult.setRecords(records);
    return pageResult;
  }
}

package com.sonet.bpm.service;

import io.minio.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class MinioService {

  private final MinioClient minioClient;
  private final String bucketName = "nghi-phep";

  public MinioService(MinioClient minioClient) {
    this.minioClient = minioClient;
  }

  public void createBucketIfNotExists() throws Exception {
    boolean found = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
    if (!found) {
      log.info("Bucket '{}' does not exist, creating...", bucketName);
      minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
      log.info("Bucket '{}' created successfully.", bucketName);
    } else {
      log.info("Bucket '{}' already exists.", bucketName);
    }
  }

  public InputStream getObject(String fileName) {
    try {
      log.info("Getting object '{}' from bucket '{}'", fileName, bucketName);
      InputStream objectStream =
          minioClient.getObject(
              GetObjectArgs.builder().bucket(bucketName).object(fileName).build());
      log.info("Successfully got object '{}'", fileName);
      return objectStream;
    } catch (Exception e) {
      log.error("Error getting object '{}': {}", fileName, e.getMessage());
      return null;
    }
  }

  public void upload(String fileName, ByteArrayOutputStream data) throws Exception {
    ByteArrayInputStream bais = new ByteArrayInputStream(data.toByteArray());
    try {
      log.info("Uploading object '{}' to bucket '{}'", fileName, bucketName);
      minioClient.putObject(
          PutObjectArgs.builder().bucket(bucketName).object(fileName).stream(bais, data.size(), -1)
              .contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
              .build());
      log.info("Upload successful: '{}'", fileName);
    } catch (Exception e) {
      log.error("Upload failed for '{}': {}", fileName, e.getMessage());
      throw e;
    }
  }
}

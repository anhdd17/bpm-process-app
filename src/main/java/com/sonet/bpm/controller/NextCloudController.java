package com.sonet.bpm.controller;

import com.sonet.bpm.service.NextCloudService;
import java.io.IOException;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/upload/nextcloud")
public class NextCloudController {
  @Autowired private NextCloudService nextCloudService;

  @PostMapping
  public ResponseEntity<String> uploadFile() throws IOException {
    Path filePath = Path.of("/home/anhdd/Documents/linux-command.txt");
    nextCloudService.uploadFileToNextCloud(filePath);
    return ResponseEntity.ok("File uploaded to NextCloud.");
  }
}

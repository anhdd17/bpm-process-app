package com.sonet.bpm.worker;

import com.sonet.bpm.client.ToolsClient;
import com.sonet.bpm.config.NextCloudProperties;
import com.sonet.bpm.service.NextCloudService;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NextCloudProcessHandler {
  @Autowired NextCloudService nextCloudService;
  @Autowired NextCloudProperties nextCloudProperties;
  @Autowired ToolsClient toolsClient;

  @JobWorker(type = "uploadFileToNextCloud")
  public void uploadFileToNextCloud(final JobClient client, final ActivatedJob job) {
    log.info("Handling aggregate results for process instance {}", job.getProcessInstanceKey());
    Map<String, Object> variables = job.getVariablesAsMap();
    String fileBase64 = String.valueOf(variables.getOrDefault("fileBase64", ""));
    String fileName = String.valueOf(variables.getOrDefault("fileName", "uploaded-file.txt"));
    Map<String, Object> variablesReturn = new HashMap<>();
    String linkFileSharing = "";
    try {
      // Decode base64 to bytes
      byte[] fileBytes = Base64.getDecoder().decode(fileBase64);
      Path tempDir = Files.createTempDirectory("upload-temp-");
      Path tempFile = tempDir.resolve(fileName);
      Files.write(tempFile, fileBytes);
      linkFileSharing = nextCloudService.uploadFileToNextCloud(tempFile);
      log.info("Uploaded file '{}.{}' to NextCloud", fileName);
      Files.deleteIfExists(tempFile);
    } catch (IOException e) {
      new RuntimeException("Failed to save or upload file", e);
    }
    // Complete the job
    variablesReturn.put("linkFileSharing", linkFileSharing);
    // Complete the job and return results to the process instance
    client
        .newCompleteCommand(job.getKey())
        .variables(variablesReturn) // Send the updated results to process variables
        .send()
        .join();
  }

  @JobWorker(type = "shareFileToPublicLink")
  public void shareFileToNextCloud(final JobClient client, final ActivatedJob job) {
    log.info("Handling shareFileToNextCloud for process instance {}", job.getProcessInstanceKey());
    Map<String, Object> variables = job.getVariablesAsMap();
    Map<String, Object> variablesReturn = new HashMap<>();
    String linkFileSharing = String.valueOf(variables.getOrDefault("linkFileSharing", ""));
    String publicShareLink = "";
    try {
      publicShareLink = nextCloudService.createPublicShareLink(linkFileSharing);
      log.info("Public share link created: {}", publicShareLink);
    } catch (Exception e) {
      log.error("Failed to create public share link for {}", linkFileSharing, e);
      throw new RuntimeException("Failed to create public share link", e);
    }
    variablesReturn.put("publicShareLink", publicShareLink);
    client.newCompleteCommand(job.getKey()).variables(variablesReturn).send().join();
  }

  @JobWorker(type = "shareFileWithUser")
  public void shareFileWithUsers(final JobClient client, final ActivatedJob job) {
    log.info("Handling shareFileWithUser for process instance {}", job.getProcessInstanceKey());
    Map<String, Object> variables = job.getVariablesAsMap();
    Map<String, Object> variablesReturn = new HashMap<>();
    String linkFileSharing = String.valueOf(variables.getOrDefault("linkFileSharing", ""));
    String userTarget = String.valueOf(variables.getOrDefault("userTarget", ""));
    String userLinkFile = "";
    try {
      userLinkFile = nextCloudService.shareFileWithUser(linkFileSharing, userTarget);
      log.info("User share link created: {}", userLinkFile);
    } catch (Exception e) {
      log.error("Failed to create User share link for {}", linkFileSharing, e);
      throw new RuntimeException("Failed to create public share link", e);
    }
    variablesReturn.put("userLinkFile", userLinkFile);
    client.newCompleteCommand(job.getKey()).variables(variablesReturn).send().join();
  }

  @JobWorker(type = "downloadFileFromPublicLink")
  public void downloadFileFromPublicLink(final JobClient client, final ActivatedJob job) {
    log.info(
        "📥 Handling downloadFileFromPublicLink for process instance {}",
        job.getProcessInstanceKey());
    Map<String, Object> variables = job.getVariablesAsMap();
    String publicShareUrl = String.valueOf(variables.getOrDefault("publicShareLink", ""));
    String downloadDirStr = nextCloudProperties.getDirectory();
    Path downloadDir = Path.of(downloadDirStr);
    try {
      nextCloudService.downloadFileFromPublicShare(publicShareUrl, downloadDir);
      client.newCompleteCommand(job.getKey()).send().join();
    } catch (Exception e) {
      log.error("❌ Failed to download file from {}", publicShareUrl, e);
      throw new RuntimeException("Download failed from public share link", e);
    }
  }

  @JobWorker(type = "generatePdfBase64")
  public void generatePdfBase64(final JobClient client, final ActivatedJob job) {
    log.info("🔧 Starting PDF generation and Base64 encoding...");

    Map<String, Object> variables = job.getVariablesAsMap();
    Map<String, Object> variablesReturn = new HashMap<>();

    try {
      String templateName = (String) variables.get("templateName");
      Object textValues = variables.get("textValues");
      Object tableValues = variables.get("tableValues");
      // Call helper method
      String base64 =
          toolsClient.callGeneratePdfAndEncodeBase64(templateName, textValues, tableValues);
      variablesReturn.put("fileBase64", base64);
      variablesReturn.put("fileName", templateName);
      variablesReturn.put("fileExtension", "pdf");

      log.info("✅ Successfully generated PDF and encoded to Base64.");
    } catch (Exception e) {
      log.error("❌ Exception during PDF generation", e);
      throw new RuntimeException("Failed to generate PDF", e);
    }

    // Gửi kết quả trả về
    client.newCompleteCommand(job.getKey()).variables(variablesReturn).send().join();
  }
}

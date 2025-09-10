package com.sonet.bpm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sonet.bpm.config.NextCloudProperties;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Service
public class NextCloudService {
  @Autowired private RestTemplate restTemplate;
  @Autowired private NextCloudProperties nextCloudProps;

  public String uploadFileToNextCloud(Path filePath) throws IOException {
    // 1. Read file content
    byte[] fileBytes = Files.readAllBytes(filePath);
    //    ByteArrayResource resource = new ByteArrayResource(fileBytes);
    // 2. Set headers
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(
        MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
    // 3.Get file name from path
    String fileName = filePath.getFileName().toString();
    String uploadUrl =
        nextCloudProps.getBaseUrl()
            + nextCloudProps.getDocumentPath()
            + nextCloudProps.getUsername()
            + "/Documents/"
            + fileName;
    String base64Creds =
        Base64.getEncoder()
            .encodeToString(
                (nextCloudProps.getUsername() + ":" + nextCloudProps.getPassword())
                    .getBytes(StandardCharsets.UTF_8));
    headers.set("Authorization", "Basic " + base64Creds);
    // Optional Cookie headers (depends on if session cookies are required)
    headers.set("Cookie", "nc_sameSiteCookielax=true; nc_sameSiteCookiestrict=true");
    HttpEntity<byte[]> requestEntity = new HttpEntity<>(fileBytes, headers);
    // 5. Make PUT request
    ResponseEntity<String> response =
        restTemplate.exchange(uploadUrl, HttpMethod.PUT, requestEntity, String.class);
    // 6. Check response
    if (response.getStatusCode().is2xxSuccessful()) {
      log.info("Upload successful!");
    } else {
      log.info("Failed to upload: {}", response.getStatusCode());
    }
    return "/Documents/" + fileName;
  }

  public String createPublicShareLink(String filePathRelativeToRoot) {
    HttpHeaders headers = new HttpHeaders();
    String url = nextCloudProps.getBaseUrl() + nextCloudProps.getShareApiPath();
    headers.set("OCS-APIRequest", "true");
    headers.setBasicAuth(nextCloudProps.getUsername(), nextCloudProps.getPassword());
    headers.set("Cookie", "nc_sameSiteCookielax=true; nc_sameSiteCookiestrict=true");
    headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

    MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
    body.add("path", filePathRelativeToRoot);
    body.add("shareType", "3"); // Public link
    body.add("permissions", "1"); // Read only

    HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

    ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);

    if (response.getStatusCode().is2xxSuccessful()) {
      log.info("Share link created successfully!");
      String responseBody = response.getBody();
      return extractShareUrlFromJson(responseBody);
    } else {
      log.warn("Failed to create share: {}", response.getStatusCode());
      return null;
    }
  }

  public String shareFileWithUser(String filePath, String targetUser) {
    HttpHeaders headers = new HttpHeaders();
    String url = nextCloudProps.getBaseUrl() + nextCloudProps.getShareApiPath();
    headers.set("OCS-APIRequest", "true");
    headers.setBasicAuth(nextCloudProps.getUsername(), nextCloudProps.getPassword());
    headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
    MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
    body.add("path", filePath);
    body.add("shareType", "0");
    body.add("shareWith", targetUser);
    body.add("permissions", "1");
    body.add("note", "Chia sẻ tài liệu bảo mật");
    body.add("sendMail", "true");
    HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);
    ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);

    if (response.getStatusCode().is2xxSuccessful()) {
      log.info("shareFileWithUser link created successfully!");
      String responseBody = response.getBody();
      return extractInternalShareLinkFromJson(responseBody);
    } else {
      throw new RuntimeException("Failed to share with user: " + response.getStatusCode());
    }
  }

  // function to downlaod file from nextcloud to local disk
  public Path downloadFileFromPublicShare(String shareUrl, Path targetDir) {
    try {
      log.info("📥 Bắt đầu tải file từ Nextcloud, URL gốc: {}", shareUrl);

      if (!shareUrl.endsWith("/download")) {
        shareUrl = shareUrl.endsWith("/") ? shareUrl + "download" : shareUrl + "/download";
      }
      log.debug("🔗 URL tải file thực tế: {}", shareUrl);

      HttpHeaders headers = new HttpHeaders();
      headers.set("User-Agent", "SpringBoot-FileDownloader");
      HttpEntity<Void> request = new HttpEntity<>(headers);

      log.debug("📡 Gửi request tải file với headers: {}", headers);

      ResponseEntity<byte[]> response =
          restTemplate.exchange(shareUrl, HttpMethod.GET, request, byte[].class);

      log.info("📩 Nhận response từ Nextcloud với status: {}", response.getStatusCode());

      if (response.getStatusCode().is2xxSuccessful()) {
        // Ensure targetDir exists
        Files.createDirectories(targetDir);
        log.debug("📂 Đảm bảo thư mục tồn tại: {}", targetDir.toAbsolutePath());

        // Try to get filename from headers
        String contentDisposition = response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
        String fileName = "downloaded-file";
        if (contentDisposition != null && contentDisposition.contains("filename=")) {
          fileName = contentDisposition.split("filename=")[1].replace("\"", "").trim();
          log.debug("📑 Lấy được tên file từ header: {}", fileName);
        } else {
          log.warn(
              "⚠️ Không tìm thấy filename trong Content-Disposition, sử dụng tên mặc định: {}",
              fileName);
        }

        // Write file to targetDir
        Path outputFile = targetDir.resolve(fileName);
        Files.write(outputFile, response.getBody());

        long fileSize = response.getBody() != null ? response.getBody().length : 0;
        log.info("✅ File đã tải xong: {} ({} bytes)", outputFile.toAbsolutePath(), fileSize);

        return outputFile;
      } else {
        log.warn("❌ Failed to download file: {}", response.getStatusCode());
        return null;
      }
    } catch (Exception e) {
      log.error("❌ Lỗi khi tải file từ Nextcloud", e);
      throw new RuntimeException("❌ Error downloading file", e);
    }
  }

  public String extractShareUrlFromJson(String jsonString) {
    try {
      ObjectMapper mapper = new ObjectMapper();
      JsonNode root = mapper.readTree(jsonString);
      return root.path("ocs").path("data").path("url").asText();
    } catch (Exception e) {
      throw new RuntimeException("Failed to parse share URL from JSON", e);
    }
  }

  // function to build external link from response API share file to users
  public String extractInternalShareLinkFromJson(String json) {
    try {
      ObjectMapper mapper = new ObjectMapper();
      JsonNode root = mapper.readTree(json);
      JsonNode fileSourceNode = root.path("ocs").path("data").path("file_source");
      if (fileSourceNode.isMissingNode() || fileSourceNode.isNull()) {
        throw new IllegalArgumentException("Can not file 'file_source' in response JSON.");
      }
      String fileSourceId = fileSourceNode.asText();
      return nextCloudProps.getBaseUrl() + "/f/" + fileSourceId;
    } catch (Exception e) {
      throw new RuntimeException("Can not file 'file_source' in response JSON", e);
    }
  }
}

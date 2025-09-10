package com.sonet.bpm.controller;

import com.sonet.bpm.dto.EmailRequestDTO;
import com.sonet.bpm.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/email")
@RequiredArgsConstructor
public class EmailController {
  private final EmailService emailService;

  @PostMapping("/send")
  public ResponseEntity<?> sendEmail(@RequestBody EmailRequestDTO request) {
    log.info("Nhận yêu cầu gửi email tới: {}", request.getEmailReceiver());
    log.debug("Nội dung yêu cầu: {}", request);

    try {
      emailService.sendHtmlEmail(
          request.getEmailReceiver(),
          request.getModel(),
          request.getFilePath(),
          request.getSubjectEmail(),
          request.getTemplateName());
      log.info("✅ Email gửi thành công tới: {}", request.getEmailReceiver());
      return ResponseEntity.ok("✅ Email đã được gửi thành công!");
    } catch (Exception e) {
      log.error("❌ Gửi email thất bại tới: {}", request.getEmailReceiver(), e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body("❌ Gửi email thất bại: " + e.getMessage());
    }
  }
}

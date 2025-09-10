//package com.sonet.bpm.service;
//
//import freemarker.template.Configuration;
//import freemarker.template.Template;
//import freemarker.template.TemplateException;
//import jakarta.mail.MessagingException;
//import jakarta.mail.internet.MimeMessage;
//import java.io.File;
//import java.io.IOException;
//import java.io.StringWriter;
//import java.util.*;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Qualifier;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.core.io.ByteArrayResource;
//import org.springframework.core.io.FileSystemResource;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.mail.javamail.MimeMessageHelper;
//import org.springframework.stereotype.Service;
//
//@Service
//@Slf4j
//// @RequiredArgsConstructor
//public class EmailService {
//
//  @Value("${service-notification-bot.email}")
//  private String emailSender;
//
//  @Value("${service-notification-bot.senderName}")
//  private String senderName;
//
//  private final JavaMailSender mailSender;
//  private final Configuration freemarkerConfig;
//
//  public EmailService(
//      JavaMailSender mailSender,
//      @Qualifier("emailFreemarkerConfig") Configuration freemarkerConfig) {
//    this.mailSender = mailSender;
//    this.freemarkerConfig = freemarkerConfig;
//  }
//
//  public void sendEmailWithAttachment(
//      List<String> to,
//      String subject,
//      String templateName,
//      Map<String, Object> model,
//      String filePath)
//      throws MessagingException, IOException, TemplateException {
//
//    log.info("Bắt đầu gửi email tới: {}", to);
//    log.debug("Subject: {}, Template: {}, File đính kèm: {}", subject, templateName, filePath);
//    log.debug("Dữ liệu model: {}", model);
//    MimeMessage message = mailSender.createMimeMessage();
//    MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
//    //    helper.setTo(to.toArray(new String[0]));
//    helper.setTo(to.stream().toArray(String[]::new));
//    helper.setSubject(subject);
//    helper.setFrom(emailSender, senderName);
//    if (filePath != null && !filePath.isBlank()) {
//      File file = new File(filePath);
//      if (file.exists()) {
//        log.info("📎 Đã đính kèm file: {}", file.getName());
//        helper.addAttachment(file.getName(), new FileSystemResource(file));
//      } else {
//        log.warn("Tệp đính kèm không tồn tại: {}", filePath);
//      }
//    }
//    Template template = freemarkerConfig.getTemplate(templateName + ".ftl");
//    StringWriter writer = new StringWriter();
//    template.process(model, writer);
//    helper.setText(writer.toString(), true);
//
//    // Đính kèm file nếu có
//    if (filePath != null && !filePath.isBlank()) {
//      File file = new File(filePath);
//      if (file.exists()) {
//        helper.addAttachment(file.getName(), new FileSystemResource(file));
//      } else {
//        log.warn("Tệp đính kèm không tồn tại: {}", filePath);
//      }
//    }
//
//    mailSender.send(message);
//  }
//
//  public void sendHtmlEmail(
//      List<String> to,
//      Map<String, Object> model,
//      String filePath,
//      String subjectEmail,
//      String templateName)
//      throws MessagingException, IOException, TemplateException {
//    log.info("Bắt đầu gửi email tới: {}", to);
//    log.debug("Subject: {}, Template: {}, File đính kèm: {}", subjectEmail, templateName, filePath);
//    log.debug("Dữ liệu model: {}", model);
//    MimeMessage message = mailSender.createMimeMessage();
//    MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
//    helper.setTo(to.stream().toArray(String[]::new));
//    helper.setSubject(subjectEmail);
//    helper.setFrom(emailSender, senderName);
//    if (filePath != null && !filePath.isBlank()) {
//      File file = new File(filePath);
//      if (file.exists()) {
//        log.info("Đã đính kèm file: {}", file.getName());
//        helper.addAttachment(file.getName(), new FileSystemResource(file));
//      } else {
//        log.warn("Tệp đính kèm không tồn tại: {}", filePath);
//      }
//    }
//    Template template = freemarkerConfig.getTemplate(templateName + ".ftl");
//    StringWriter writer = new StringWriter();
//    template.process(model, writer);
//    String html = writer.toString();
//    helper.setText(html, true);
//    if (model.containsKey("qrcodeBase64")) {
//      String rawData = (String) model.get("qrcodeBase64");
//      log.info("rawData value{}", rawData);
//      try {
//        byte[] imageBytes = Base64.getDecoder().decode(rawData);
//        log.info("Start decode base64");
//        helper.addInline("qrcodeImage", new ByteArrayResource(imageBytes), "image/png");
//        log.info("Image length = {}", imageBytes.length);
//        log.info("Đã đính kèm ảnh từ Base64 thành attachment.png");
//      } catch (IllegalArgumentException e) {
//        log.error("Lỗi decode Base64 cho ảnh đính kèm: {}", e.getMessage());
//      }
//    }
//    mailSender.send(message);
//  }
//}


package com.sonet.bpm.service;

import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.util.*;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@Slf4j
// @RequiredArgsConstructor
public class EmailService {

    @Value("${service-notification-bot.email}")
    private String emailSender;

    @Value("${service-notification-bot.senderName}")
    private String senderName;

    private final JavaMailSender mailSender;
    private final Configuration freemarkerConfig;

    public EmailService(
            JavaMailSender mailSender,
            @Qualifier("emailFreemarkerConfig") Configuration freemarkerConfig) {
        this.mailSender = mailSender;
        this.freemarkerConfig = freemarkerConfig;
    }

    public void sendEmailWithAttachment(
            List<String> to,
            String subject,
            String templateName,
            Map<String, Object> model,
            String filePath)
            throws MessagingException, IOException, TemplateException {

        log.info("Bắt đầu gửi email tới: {}", to);
        log.debug("Subject: {}, Template: {}, File đính kèm: {}", subject, templateName, filePath);
        log.debug("Dữ liệu model: {}", model);
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        //    helper.setTo(to.toArray(new String[0]));
        helper.setTo(to.stream().toArray(String[]::new));
        helper.setSubject(subject);
        helper.setFrom(emailSender, senderName);
        if (filePath != null && !filePath.isBlank()) {
            File file = new File(filePath);
            if (file.exists()) {
                log.info("📎 Đã đính kèm file: {}", file.getName());
                helper.addAttachment(file.getName(), new FileSystemResource(file));
            } else {
                log.warn("Tệp đính kèm không tồn tại: {}", filePath);
            }
        }
        Template template = freemarkerConfig.getTemplate(templateName + ".ftl");
        StringWriter writer = new StringWriter();
        template.process(model, writer);
        helper.setText(writer.toString(), true);

        // Đính kèm file nếu có
        if (filePath != null && !filePath.isBlank()) {
            File file = new File(filePath);
            if (file.exists()) {
                helper.addAttachment(file.getName(), new FileSystemResource(file));
            } else {
                log.warn("Tệp đính kèm không tồn tại: {}", filePath);
            }
        }

        mailSender.send(message);
    }

    public void sendHtmlEmail(
            List<String> to,
            Map<String, Object> model,
            String filePath,
            String subjectEmail,
            String templateName)
            throws MessagingException, IOException, TemplateException {
        log.info("Bắt đầu gửi email tới: {}", to);
        log.debug("Subject: {}, Template: {}, File đính kèm: {}", subjectEmail, templateName, filePath);
        log.debug("Dữ liệu model: {}", model);
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        //    helper.setTo(to.toArray(new String[0]));
        helper.setTo(to.stream().toArray(String[]::new));
        helper.setSubject(subjectEmail);
        helper.setFrom(emailSender, senderName);
        if (filePath != null && !filePath.isBlank()) {
            File file = new File(filePath);
            if (file.exists()) {
                log.info("Đã đính kèm file: {}", file.getName());
                helper.addAttachment(file.getName(), new FileSystemResource(file));
            } else {
                log.warn("Tệp đính kèm không tồn tại: {}", filePath);
            }
        }
        Template template = freemarkerConfig.getTemplate(templateName + ".ftl");
        StringWriter writer = new StringWriter();
        template.process(model, writer);
        String html = writer.toString();
        helper.setText(html, true);
        if (model.containsKey("qrcodeBase64")) {
            String rawData = (String) model.get("qrcodeBase64");
            try {
                // Nếu có prefix "data:image/png;base64," thì bỏ đi
                if (rawData.startsWith("data:")) {
                    int commaIndex = rawData.indexOf(',');
                    if (commaIndex != -1) {
                        rawData = rawData.substring(commaIndex + 1);
                    }
                }
                byte[] imageBytes = Base64.getDecoder().decode(rawData.trim());
                model.put("qrcode_cid", "qrcodeImage");
                helper.addInline("qrcodeImage", new ByteArrayResource(imageBytes), "image/png");
            } catch (IllegalArgumentException e) {
                log.info("Lỗi decode Base64 cho QR code: {}", e.getMessage());
            }
        }

        mailSender.send(message);
    }
}

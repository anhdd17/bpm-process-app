package com.sonet.bpm.service;

import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ContentService {
  public String buildNotificationContent(
      Map variables, String templateMessage, String notificationMethod) {
    return "html content";
  }
}

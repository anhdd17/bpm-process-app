package com.sonet.bpm.service;

import com.sonet.bpm.config.CommonVariables;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class NotificationService {
  public void sendNotification(
      String templateMessage,
      String notificationMethod,
      List<String> participants,
      String content) {
    switch (notificationMethod) {
      case CommonVariables.NOTIFICATION_METHOD_SMS:
        {
          break;
        }
      case CommonVariables.NOTIFICATION_METHOD_EMAIL:
        {
          break;
        }
      case CommonVariables.NOTIFICATION_METHOD_TELEGRAM:
        {
          break;
        }
      case CommonVariables.NOTIFICATION_METHOD_SIGNET:
        {
          break;
        }
      default:
        {
          break;
        }
    }
  }

  private void sendEmailNotification(
      String templateMessage, String contents, List<String> participants) {}

  private void sendSignetNotification(
      String templateMessage, String contents, List<String> participants) {}
}

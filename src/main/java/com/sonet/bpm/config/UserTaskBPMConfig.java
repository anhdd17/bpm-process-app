package com.sonet.bpm.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "user-task-xdd")
public class UserTaskBPMConfig {
  private String create_task_cbtt4;
  private String create_task_ldtt4;
  private String create_task_ldc;
  private String create_task_tlp;
  private String create_task_vt;
  private String create_task_kt;
  private String create_task_xnhs;
}

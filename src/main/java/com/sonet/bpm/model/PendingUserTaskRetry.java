package com.sonet.bpm.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "pending_usertask_retry")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PendingUserTaskRetry {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "process_instance_id", nullable = false, length = 255)
  private String processInstanceId;

  @Column(name = "user_task_key", nullable = false, length = 255)
  private String userTaskKey;

  @Column(name = "extra_params", columnDefinition = "TEXT")
  private String extraParamsJson; // convert Map<String, String> -> JSON string

  @Column(name = "params_search", columnDefinition = "TEXT")
  private String paramsSearch; // convert Map<String, String> -> JSON string

  @Column(name = "retry_count")
  private Integer retryCount;

  @Column(name = "last_error_message", columnDefinition = "TEXT")
  private String lastErrorMessage;

  @Column(name = "created_at")
  private LocalDateTime createdAt;

  @Column(name = "updated_at")
  private LocalDateTime updatedAt;

  @Column(name = "source_type", length = 50)
  private String sourceType;

  @Column(name = "retry_status", length = 20)
  private String retryStatus; // "PENDING", "SUCCESS", "FAILED"
}

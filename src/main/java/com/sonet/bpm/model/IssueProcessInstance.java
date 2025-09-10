package com.sonet.bpm.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// import org.hibernate.annotations.TypeDef;

// @Document(collection = "issue_process_instances")
// @Data
// @Builder
// @NoArgsConstructor
// @AllArgsConstructor
// public class IssueProcessInstance {
//
//  @Id private String id;
//
//  private String issueKey;
//  private String issueStatus;
//  private String projectKey;
//  private Long processInstanceId;
//  private Map<String, Object> payload;
//
//  @Builder.Default private LocalDateTime createdAt = LocalDateTime.now();
// }

@Entity
@Table(name = "issue_process_instances")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IssueProcessInstance {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "issue_key")
  private String issueKey;

  @Column(name = "issue_status")
  private String issueStatus;

  @Column(name = "project_key")
  private String projectKey;

  @Column(name = "process_instance_id")
  private Long processInstanceId;

  @Column(name = "payload", columnDefinition = "TEXT")
  private String payload;

  @Column(name = "created_at")
  @Builder.Default
  private LocalDateTime createdAt = LocalDateTime.now();
}

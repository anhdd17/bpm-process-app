package com.sonet.bpm.model;

import com.sonet.bpm.common.enums.UserTaskStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "bpm_user_task")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class BpmUserTask {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "my_entity_seq")
  @SequenceGenerator(
      name = "my_entity_seq",
      sequenceName = "my_entity_sequence",
      allocationSize = 50)
  private Long autoId;

  private String projectCode;
  private String tenancy;
  private String targetProjectCode;
  private String targetTaskId;
  private String processInstanceKey;
  private String processDefinitionKey;
  private String userTaskDefinitionId;
  private String taskKeyFilter;

  @CreatedDate
  @Column(nullable = false, updatable = false)
  private LocalDateTime createdAt;

  private String createdBy;

  private String taskName;
  private String assignee;
  private String sla;
  private String groupCandidate;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(columnDefinition = "jsonb") // PostgreSQL
  private Map<String, Object> extraInfomations;

  @Enumerated(EnumType.STRING) // <--- dùng enum
  private UserTaskStatus status;

  private LocalDateTime completedAt;
}

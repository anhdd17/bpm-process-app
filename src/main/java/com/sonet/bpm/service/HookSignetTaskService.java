package com.sonet.bpm.service;

import com.sonet.bpm.config.SignetStatusIdConfig;
import com.sonet.bpm.config.UserTaskBPMConfig;
import com.sonet.bpm.model.SignetTask;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class HookSignetTaskService {

  @Autowired private UserTaskService userTaskService;
  @Autowired private SignetTaskService signetTaskService;
  private final SignetStatusIdConfig statusIdConfig;
  private final UserTaskBPMConfig userTaskBPMConfig;

  public void handleStatusTransition(Map<String, String> data) {
    try {
      String taskId = data.get("task_id");
      String oldStatusId = data.get("old_status_id");
      String newStatusId = data.get("new_status_id");
      if (taskId == null || oldStatusId == null || newStatusId == null) {
        log.warn("⚠️  task_id or status_id is null");
        return;
      }

      log.info(
          "🔍 Processing taskId [{}]: oldStatusId {} → newStatusId {}",
          taskId,
          oldStatusId,
          newStatusId);

      SignetTask signetTaskFromDb = signetTaskService.getSignetTaskByTaskId(taskId);
      Map<String, String> extraParams = new HashMap<>();

      if (oldStatusId.equals(statusIdConfig.getWaiting())
          && newStatusId.equals(statusIdConfig.getAccept())) {

        log.info("Chuyển từ 'CẦN THỰC HIỆN' sang 'ĐỒNG Ý' → xử lý duyệt CV");
        setApprovalPhase(signetTaskFromDb.getTaskDefinitionId(), extraParams);

        completeTask(signetTaskFromDb, extraParams);

      } else if (oldStatusId.equals(statusIdConfig.getWaiting())
          && newStatusId.equals(statusIdConfig.getReject())) {

        log.info(
            "🟢 Chuyển từ 'CẦN THỰC HIỆN' sang 'TỪ CHỐI' → xử lý từ chối CV -> tạo task cho cbvt");
        completeTask(signetTaskFromDb, extraParams);

      } else if (newStatusId.equals(statusIdConfig.getCbvtAccept())) {

        log.info("CBVT đồng ý luồng đi tiếp");
        completeTask(signetTaskFromDb, extraParams);

      } else {
        log.info("⚠️ Trạng thái chuyển đổi không được xử lý: {} → {}", oldStatusId, newStatusId);
      }
    } catch (Exception e) {
      log.error("❌ Lỗi khi xử lý handleStatusTransition", e);
    }
  }

  /** Helper: Gọi completeUserTask với tham số cố định. */
  private void completeTask(SignetTask task, Map<String, String> extraParams) {
    userTaskService.completeUserTask(
        task.getProcessInstanceKey(),
        task.getTaskDefinitionId(),
        "BRAND_NAME_USER_TASK",
        extraParams,
        true);
  }

  /** Helper: Gán giá trị approval_phase dựa vào taskDefinitionId. */
  private void setApprovalPhase(String taskDefinitionId, Map<String, String> extraParams) {
    if (taskDefinitionId.equalsIgnoreCase(userTaskBPMConfig.getCreate_task_cbtt4())) {
      extraParams.put("approval_phase1", "yes");
    } else if (taskDefinitionId.equalsIgnoreCase(userTaskBPMConfig.getCreate_task_ldtt4())) {
      extraParams.put("approval_phase2", "yes");
    } else if (taskDefinitionId.equalsIgnoreCase(userTaskBPMConfig.getCreate_task_ldc())) {
      extraParams.put("approval_phase3", "yes");
    }
  }
}

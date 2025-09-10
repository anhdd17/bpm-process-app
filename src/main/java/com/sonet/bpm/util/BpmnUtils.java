package com.sonet.bpm.util;

import io.camunda.zeebe.model.bpmn.Bpmn;
import io.camunda.zeebe.model.bpmn.BpmnModelInstance;
import io.camunda.zeebe.model.bpmn.instance.Activity;
import io.camunda.zeebe.model.bpmn.instance.SubProcess;
import java.io.ByteArrayInputStream;
import java.util.Collection;

public class BpmnUtils {
  public static void main(String[] args) throws Exception {
    String bpmnXml = "Output XML được call từ API";
    // Parse XML thành model
    BpmnModelInstance modelInstance =
        Bpmn.readModelFromStream(new ByteArrayInputStream(bpmnXml.getBytes()));

    Collection<SubProcess> subProcessesEvent =
        modelInstance.getModelElementsByType(SubProcess.class);

    for (SubProcess sp : subProcessesEvent) {
      if (sp.triggeredByEvent()) {
        System.out.println("Event SubProcess: " + sp.getName());
      } else {
        System.out.println("Normal SubProcess: " + sp.getName());
      }

      // Lấy các activity bên trong
      Collection<Activity> activities = sp.getChildElementsByType(Activity.class);
      for (Activity activity : activities) {
        System.out.println(
            "  Activity: "
                + activity.getName()
                + " ("
                + activity.getElementType().getTypeName()
                + ")");
      }
    }
  }
}

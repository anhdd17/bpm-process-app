package com.sonet.bpm.controller;

import com.sonet.bpm.model.SoarProcess;
import com.sonet.bpm.service.SoarService;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/soar-processes")
@RequiredArgsConstructor
public class SoarProcessController {

  private final SoarService soarService;

  @GetMapping
  public List<String> getProcessInstanceKeysByCaseId(@RequestParam("caseId") String caseId) {
    return soarService.getProcessesByCaseId(caseId).stream()
        .map(SoarProcess::getProcessInstanceKey)
        .collect(Collectors.toList());
  }
}

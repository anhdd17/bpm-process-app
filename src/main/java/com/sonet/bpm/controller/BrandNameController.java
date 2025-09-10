package com.sonet.bpm.controller;

import com.sonet.bpm.dto.DocumentRequest;
import com.sonet.bpm.dto.ProcessDocumentResult;
import com.sonet.bpm.service.DocumentProcessService;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/brandname")
public class BrandNameController {
  private final DocumentProcessService documentService;

  public BrandNameController(DocumentProcessService documentService) {
    this.documentService = documentService;
  }

  @PostMapping("/process")
  public ResponseEntity<?> trigger(@Valid @RequestBody DocumentRequest req) {
    ProcessDocumentResult result = documentService.processDocument(req);
    if (result.isSuccess()) {
      return ResponseEntity.ok(Map.of("status", "OK", "tasks", result.getData()));
    } else {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST)
          .body(Map.of("status", "FAILED", "error", result.getError()));
    }
  }
}

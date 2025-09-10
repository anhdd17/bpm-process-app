package com.sonet.bpm.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.sonet.bpm.util.CsvToListDeserializer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmailRequestDTO {

  @NotBlank(message = "Template name is required")
  private String templateName;

  @NotBlank(message = "Subject is required")
  private String subjectEmail;

  @NotEmpty(message = "At least one email receiver is required")
  @JsonDeserialize(using = CsvToListDeserializer.class)
  private List<@Email(message = "Invalid email format") String> emailReceiver;

  private String filePath;

  @NotNull(message = "Model data is required")
  private Map<String, Object> model;
}

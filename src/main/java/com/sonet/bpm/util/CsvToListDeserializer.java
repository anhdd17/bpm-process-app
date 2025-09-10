package com.sonet.bpm.util;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class CsvToListDeserializer extends JsonDeserializer<List<String>> {

  @Override
  public List<String> deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
    String csv = p.getValueAsString();
    return Arrays.stream(csv.split(",")).map(String::trim).collect(Collectors.toList());
  }
}

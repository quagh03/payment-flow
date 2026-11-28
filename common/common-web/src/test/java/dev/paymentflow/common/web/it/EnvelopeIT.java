package dev.paymentflow.common.web.it;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class EnvelopeIT {

  @Autowired
  private MockMvc mvc;

  @Test
  void returnsTheSuccessEnvelope() throws Exception {
    var result = mvc.perform(get("/it/ok"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("SUCCESS"))
        .andExpect(jsonPath("$.message").value("OK"))
        .andExpect(jsonPath("$.data.correlationId").exists())
        .andExpect(jsonPath("$.correlationId").exists())
        .andExpect(jsonPath("$.errors").doesNotExist())
        .andExpect(jsonPath("$.timestamp", matchesPattern(
            "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z$")))
        .andReturn();

    var body = JsonMapper.builder().build().readTree(result.getResponse().getContentAsString());
    assertEquals(body.get("correlationId").stringValue(), body.get("data").get("correlationId").stringValue());
  }
}

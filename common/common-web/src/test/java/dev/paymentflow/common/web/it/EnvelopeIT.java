package dev.paymentflow.common.web.it;

import dev.paymentflow.common.correlation.Correlation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import tools.jackson.databind.json.JsonMapper;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
public class EnvelopeIT {

  private static final String UUID_PATTERN =
      "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$";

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

  @Test
  void returnsABusinessError(CapturedOutput output) throws Exception {
    mvc.perform(get("/it/business"))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("TEST_UNPROCESSABLE"))
        .andExpect(jsonPath("$.message").value("Cannot be processed"))
        .andExpect(jsonPath("$.errors[0].field").value("amount"))
        .andExpect(jsonPath("$.errors[0].message").value("must be greater than 0"))
        .andExpect(jsonPath("$.data").doesNotExist());

    assertTrue(output.getAll().contains("Business failure TEST_UNPROCESSABLE"));
    assertFalse(output.getAll().contains("BusinessException"));
  }

  @Test
  void returnsABusinessErrorForASubclass(CapturedOutput output) throws Exception {
    mvc.perform(get("/it/business-subclass"))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("TEST_UNPROCESSABLE"))
        .andExpect(jsonPath("$.message").value("Cannot be processed"))
        .andExpect(jsonPath("$.errors[0].field").value("amount"))
        .andExpect(jsonPath("$.errors[0].message").value("must be greater than 0"))
        .andExpect(jsonPath("$.data").doesNotExist());

    assertTrue(output.getAll().contains("Business failure TEST_UNPROCESSABLE"));
    assertFalse(output.getAll().contains("BusinessException"));
  }

  @Test
  void doesNotUnwrapANestedBusinessException() throws Exception {
    mvc.perform(get("/it/nested"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
        .andExpect(jsonPath("$.message").value("An unexpected error occurred"))
        .andExpect(jsonPath("$.errors").isEmpty())
        .andExpect(jsonPath("$.data").doesNotExist());
  }

  @Test
  void hidesAnUnexpectedFailure(CapturedOutput output) throws Exception {
    var result = mvc.perform(get("/it/boom"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
        .andExpect(jsonPath("$.message").value("An unexpected error occurred"))
        .andExpect(jsonPath("$.errors").isEmpty())
        .andReturn();

    String body = result.getResponse().getContentAsString();
    assertFalse(body.contains("swordfish"));
    assertFalse(body.contains("IllegalStateException"));

    String correlationId = JsonMapper.builder().build().readTree(body).get("correlationId").stringValue();
    String log = output.getAll();
    assertTrue(log.contains("Unhandled exception"));
    assertTrue(log.contains("swordfish"));
    assertTrue(log.contains("IllegalStateException"));
    assertTrue(log.contains(correlationId));
  }

  @Test
  void hidesFrameworkExceptionsThatHaveNoHandler() throws Exception {
    assertUnexpected(post("/it/ok"), "HttpRequestMethodNotSupportedException");
    assertUnexpected(
        post("/it/validate").contentType(MediaType.APPLICATION_JSON).content("{"),
        "HttpMessageNotReadableException");
    assertUnexpected(
        post("/it/validate").contentType(MediaType.TEXT_PLAIN).content("hello"),
        "HttpMediaTypeNotSupportedException");
    assertUnexpected(get("/it/required"), "MissingServletRequestParameterException");
    assertUnexpected(get("/it/status"), "ResponseStatusException");
    assertUnexpected(get("/it/missing"), "NoResourceFoundException");
  }

  @Test
  void returnsAValidationErrorForAnInvalidBody() throws Exception {
    mvc.perform(post("/it/validate")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
        .andExpect(jsonPath("$.message").value("Request is invalid"))
        .andExpect(jsonPath("$.errors[*].field", hasItem("amount")))
        .andExpect(jsonPath("$.data").doesNotExist());
  }

  @Test
  void returnsAValidationErrorForAParameter() throws Exception {
    mvc.perform(get("/it/param"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
        .andExpect(jsonPath("$.errors[*].field", hasItem("amount")));
  }

  @Test
  void returnsAValidationErrorForAConstraint() throws Exception {
    mvc.perform(get("/it/constraint"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
        .andExpect(jsonPath("$.errors").isNotEmpty())
        .andExpect(jsonPath("$.errors[0].field").value("amount"));
  }

  @Test
  void assignsACorrelationIdWhenTheHeaderIsAbsent(CapturedOutput output) throws Exception {
    var result = mvc.perform(get("/it/ok"))
        .andExpect(status().isOk())
        .andExpect(header().string(Correlation.HEADER, matchesPattern(UUID_PATTERN)))
        .andReturn();

    String id = result.getResponse().getHeader(Correlation.HEADER);
    var body = JsonMapper.builder().build().readTree(result.getResponse().getContentAsString());
    assertEquals(id, body.get("correlationId").stringValue());
    assertEquals(id, body.get("data").get("correlationId").stringValue());
    assertTrue(output.getAll().contains("it-ok"));
    assertTrue(output.getAll().contains(id));
  }

  @Test
  void keepsACorrelationIdFromTheHeader(CapturedOutput output) throws Exception {
    var result = mvc.perform(get("/it/ok").header(Correlation.HEADER, "abc-123"))
        .andExpect(header().string(Correlation.HEADER, "abc-123"))
        .andExpect(jsonPath("$.correlationId").value("abc-123"))
        .andExpect(jsonPath("$.data.correlationId").value("abc-123"))
        .andReturn();

    assertEquals("abc-123", result.getResponse().getHeader(Correlation.HEADER));
    assertTrue(output.getAll().contains("it-ok"));
    assertTrue(output.getAll().contains("abc-123"));
  }

  @Test
  void trimsACorrelationId() throws Exception {
    mvc.perform(get("/it/ok").header(Correlation.HEADER, "  abc-123  "))
        .andExpect(header().string(Correlation.HEADER, "abc-123"))
        .andExpect(jsonPath("$.correlationId").value("abc-123"))
        .andExpect(jsonPath("$.data.correlationId").value("abc-123"));
  }

  @Test
  void keepsACorrelationIdOfLength128() throws Exception {
    String id = "c".repeat(128);
    mvc.perform(get("/it/ok").header(Correlation.HEADER, id))
        .andExpect(header().string(Correlation.HEADER, id))
        .andExpect(jsonPath("$.correlationId").value(id))
        .andExpect(jsonPath("$.data.correlationId").value(id));
  }

  @Test
  void replacesARejectedCorrelationId() throws Exception {
    assertReplaced("   ");
    assertReplaced("a".repeat(129));
    assertReplaced("abc\ndef");
  }

  @Test
  void usesOnlyTheFirstCorrelationId() throws Exception {
    mvc.perform(get("/it/ok").header(Correlation.HEADER, "abc-123", "ignored-456"))
        .andExpect(header().string(Correlation.HEADER, "abc-123"))
        .andExpect(jsonPath("$.correlationId").value("abc-123"))
        .andExpect(jsonPath("$.data.correlationId").value("abc-123"));

    var rejected = mvc.perform(get("/it/ok").header(Correlation.HEADER, "   ", "abc-123"))
        .andExpect(header().string(Correlation.HEADER, matchesPattern(UUID_PATTERN)))
        .andReturn();
    assertNotEquals("abc-123", rejected.getResponse().getHeader(Correlation.HEADER));
    assertFalse(rejected.getResponse().getContentAsString().contains("abc-123"));
  }

  private void assertReplaced(String submitted) throws Exception {
    var result = mvc.perform(get("/it/ok").header(Correlation.HEADER, submitted))
        .andExpect(header().string(Correlation.HEADER, matchesPattern(UUID_PATTERN)))
        .andReturn();
    assertNotEquals(submitted, result.getResponse().getHeader(Correlation.HEADER));
    assertFalse(result.getResponse().getContentAsString().contains(submitted));
  }

  private void assertUnexpected(RequestBuilder request, String exceptionName) throws Exception {
    String body = mvc.perform(request)
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
        .andExpect(jsonPath("$.message").value("An unexpected error occurred"))
        .andExpect(jsonPath("$.errors").isEmpty())
        .andReturn()
        .getResponse()
        .getContentAsString();
    assertFalse(body.contains(exceptionName), exceptionName);
    assertFalse(body.contains("swordfish"), exceptionName);
  }
}

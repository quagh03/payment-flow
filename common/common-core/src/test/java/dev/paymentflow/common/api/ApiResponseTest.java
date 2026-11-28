package dev.paymentflow.common.api;

import dev.paymentflow.common.correlation.Correlation;
import dev.paymentflow.common.error.CommonErrorCode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ApiResponseTest {

  @Test
  void okFillsTheSuccessShape() {
    var response = ApiResponse.ok("payload");
    assertEquals(ApiResponse.SUCCESS_CODE, response.code());
    assertEquals("OK", response.message());
    assertEquals("payload", response.data());
    assertNull(response.errors());
  }

  @Test
  void okLeavesCorrelationIdNullWhenUnbound() {
    assertNull(ApiResponse.ok("payload").correlationId());
  }

  @Test
  void okCopiesTheBoundCorrelationId() {
    ScopedValue.where(Correlation.ID, "abc").run(() ->
        assertEquals("abc", ApiResponse.ok("payload").correlationId()));
  }

  @Test
  void okSetsATimestamp() {
    assertNotNull(ApiResponse.ok("payload").timestamp());
  }

  @Test
  void failFillsTheErrorShape() {
    var response = ApiResponse.fail(CommonErrorCode.INTERNAL_ERROR, List.of());

    assertEquals("INTERNAL_ERROR", response.code());
    assertEquals("An unexpected error occurred", response.message());
    assertNull(response.data());
    assertEquals(List.of(), response.errors());
  }
}

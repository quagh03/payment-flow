package dev.paymentflow.common.api;

import dev.paymentflow.common.correlation.Correlation;
import org.junit.jupiter.api.Test;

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

}

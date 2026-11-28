package dev.paymentflow.common.correlation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class CorrelationTest {

  @Test
  void currentIsNullWhenUnbound() {
    assertNull(Correlation.current());
  }

  @Test
  void currentReturnsTheBoundId() {
    ScopedValue.where(Correlation.ID, "abc").run(() ->
        assertEquals("abc", Correlation.current()));
  }

  @Test
  void currentIsNullAgainAfterTheScopeEnds() {
    ScopedValue.where(Correlation.ID, "abc").run(() ->
        assertEquals("abc", Correlation.current()));
    assertNull(Correlation.current());
  }

  @Test
  void exposesTheHeaderAndMdcKey() {
    assertEquals("X-Correlation-Id", Correlation.HEADER);
    assertEquals("correlationId", Correlation.MDC_KEY);
  }
}

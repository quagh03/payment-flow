package dev.paymentflow.common.correlation;

public class Correlation {
  public static final String HEADER = "X-Correlation-Id";
  public static final String MDC_KEY = "correlationId";
  public static final ScopedValue<String> ID = ScopedValue.newInstance();

  public static String current() {
    return ID.isBound() ? ID.get() : null;
  }
}

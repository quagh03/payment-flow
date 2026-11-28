package dev.paymentflow.common.api;

import dev.paymentflow.common.correlation.Correlation;
import dev.paymentflow.common.error.ErrorCode;

import java.time.Instant;
import java.util.List;

public record ApiResponse<T>(
    String code,
    String message,
    T data,
    List<ApiError> errors,
    String correlationId,
    Instant timestamp) {

  public static final String SUCCESS_CODE = "SUCCESS";

  public static <T> ApiResponse<T> ok(T data) {
    return new ApiResponse<>(SUCCESS_CODE, "OK", data, null, Correlation.current(), Instant.now());
  }

  public static ApiResponse<Void> fail(ErrorCode errorCode, List<ApiError> errors) {
    return new ApiResponse<>(
        errorCode.code(),
        errorCode.defaultMessage(),
        null,
        List.copyOf(errors),
        Correlation.current(),
        Instant.now());
  }

}

package dev.paymentflow.common.error;

import dev.paymentflow.common.api.ApiError;

import java.util.List;

public class BusinessException extends RuntimeException {

  private final ErrorCode errorCode;
  private final List<ApiError> errors;

  public BusinessException(ErrorCode errorCode) {
    this(errorCode, List.of());
  }

  public BusinessException(ErrorCode errorCode, List<ApiError> errors) {
    super(errorCode.code());
    this.errorCode = errorCode;
    this.errors = List.copyOf(errors);
  }

  public ErrorCode getErrorCode() {
    return errorCode;
  }

  public List<ApiError> getErrors() {
    return errors;
  }

}

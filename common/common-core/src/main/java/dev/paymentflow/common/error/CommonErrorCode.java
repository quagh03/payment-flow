package dev.paymentflow.common.error;

import dev.paymentflow.common.api.ErrorCode;

public enum CommonErrorCode implements ErrorCode {
  VALIDATION_FAILED(400, "Request is invalid"),
  INTERNAL_ERROR(500, "An unexpected error occurred");

  private final int httpStatus;
  private final String defaultMessage;

  CommonErrorCode(int httpStatus, String defaultMessage) {
    this.httpStatus = httpStatus;
    this.defaultMessage = defaultMessage;
  }

  @Override
  public String code() {
    return name();
  }

  @Override
  public int httpStatus() {
    return httpStatus;
  }

  @Override
  public String defaultMessage() {
    return defaultMessage;
  }
}

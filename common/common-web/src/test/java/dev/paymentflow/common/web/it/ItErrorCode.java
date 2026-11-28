package dev.paymentflow.common.web.it;

import dev.paymentflow.common.error.ErrorCode;

enum ItErrorCode implements ErrorCode {
  TEST_UNPROCESSABLE(422, "Cannot be processed");

  private final int httpStatus;
  private final String defaultMessage;

  ItErrorCode(int httpStatus, String defaultMessage) {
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

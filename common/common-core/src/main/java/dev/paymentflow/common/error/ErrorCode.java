package dev.paymentflow.common.error;

public interface ErrorCode {
  String code();
  int httpStatus();
  String defaultMessage();
}

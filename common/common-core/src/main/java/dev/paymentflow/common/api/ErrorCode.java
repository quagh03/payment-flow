package dev.paymentflow.common.api;

public interface ErrorCode {
  String code();
  int httpStatus();
  String defaultMessage();
}

package dev.paymentflow.common.web;

import dev.paymentflow.common.api.ApiResponse;
import dev.paymentflow.common.error.BusinessException;
import dev.paymentflow.common.error.CommonErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  @ExceptionHandler(BusinessException.class)
  ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException exception) {
    log.warn("Business failure {}", exception.getErrorCode().code());
    return ResponseEntity
        .status(exception.getErrorCode().httpStatus())
        .body(ApiResponse.fail(exception.getErrorCode(), exception.getErrors()));
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception) {
    log.error("Unhandled exception", exception);
    return ResponseEntity
        .status(CommonErrorCode.INTERNAL_ERROR.httpStatus())
        .body(ApiResponse.fail(CommonErrorCode.INTERNAL_ERROR, List.of()));
  }
}

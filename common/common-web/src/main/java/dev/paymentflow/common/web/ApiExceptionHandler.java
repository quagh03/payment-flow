package dev.paymentflow.common.web;

import dev.paymentflow.common.api.ApiError;
import dev.paymentflow.common.api.ApiResponse;
import dev.paymentflow.common.error.BusinessException;
import dev.paymentflow.common.error.CommonErrorCode;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.MatrixVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.ArrayList;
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

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ApiResponse<Void>> handleInvalidBody(MethodArgumentNotValidException exception) {
    return validationFailed(exception.getBindingResult().getAllErrors().stream()
        .map(ApiExceptionHandler::objectError)
        .toList());
  }

  @ExceptionHandler(HandlerMethodValidationException.class)
  ResponseEntity<ApiResponse<Void>> handleMethodValidation(HandlerMethodValidationException exception) {
    var visitor = new ValidationVisitor();
    exception.visitResults(visitor);
    for (MessageSourceResolvable resolvable : exception.getCrossParameterValidationResults()) {
      visitor.errors.add(new ApiError(null, resolvableMessage(resolvable)));
    }
    return validationFailed(visitor.errors);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException exception) {
    return validationFailed(exception.getConstraintViolations().stream()
        .map(ApiExceptionHandler::constraintError)
        .toList());
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception) {
    log.error("Unhandled exception", exception);
    return ResponseEntity
        .status(CommonErrorCode.INTERNAL_ERROR.httpStatus())
        .body(ApiResponse.fail(CommonErrorCode.INTERNAL_ERROR, List.of()));
  }

  private static ResponseEntity<ApiResponse<Void>> validationFailed(List<ApiError> errors) {
    return ResponseEntity
        .status(CommonErrorCode.VALIDATION_FAILED.httpStatus())
        .body(ApiResponse.fail(CommonErrorCode.VALIDATION_FAILED, errors));
  }

  private static ApiError objectError(ObjectError error) {
    String field = error instanceof FieldError fieldError ? fieldError.getField() : error.getObjectName();
    String message = error.getDefaultMessage() != null ? error.getDefaultMessage() : error.getCode();
    return new ApiError(field, message);
  }

  private static ApiError constraintError(ConstraintViolation<?> violation) {
    return new ApiError(violation.getPropertyPath().toString(), violation.getMessage());
  }

  private static void addParameterErrors(List<ApiError> errors, ParameterValidationResult result) {
    String field = result.getMethodParameter().getParameterName();
    if (field == null) {
      field = "arg" + result.getMethodParameter().getParameterIndex();
    }
    for (MessageSourceResolvable resolvable : result.getResolvableErrors()) {
      errors.add(new ApiError(field, resolvableMessage(resolvable)));
    }
  }

  private static String resolvableMessage(MessageSourceResolvable resolvable) {
    if (resolvable.getDefaultMessage() != null) {
      return resolvable.getDefaultMessage();
    }
    String[] codes = resolvable.getCodes();
    return (codes != null && codes.length > 0) ? codes[0] : null;
  }

  private static void addObjectErrors(List<ApiError> errors, List<ObjectError> objectErrors) {
    objectErrors.stream().map(ApiExceptionHandler::objectError).forEach(errors::add);
  }

  private static final class ValidationVisitor implements HandlerMethodValidationException.Visitor {

    private final List<ApiError> errors = new ArrayList<>();

    @Override
    public void cookieValue(CookieValue cookieValue, ParameterValidationResult result) {
      addParameterErrors(errors, result);
    }

    @Override
    public void matrixVariable(MatrixVariable matrixVariable, ParameterValidationResult result) {
      addParameterErrors(errors, result);
    }

    @Override
    public void modelAttribute(@Nullable ModelAttribute modelAttribute, ParameterErrors parameterErrors) {
      addObjectErrors(errors, parameterErrors.getAllErrors());
    }

    @Override
    public void pathVariable(PathVariable pathVariable, ParameterValidationResult result) {
      addParameterErrors(errors, result);
    }

    @Override
    public void requestBody(RequestBody requestBody, ParameterErrors parameterErrors) {
      addObjectErrors(errors, parameterErrors.getAllErrors());
    }

    @Override
    public void requestBodyValidationResult(RequestBody requestBody, ParameterValidationResult result) {
      addParameterErrors(errors, result);
    }

    @Override
    public void requestHeader(RequestHeader requestHeader, ParameterValidationResult result) {
      addParameterErrors(errors, result);
    }

    @Override
    public void requestParam(@Nullable RequestParam requestParam, ParameterValidationResult result) {
      addParameterErrors(errors, result);
    }

    @Override
    public void requestPart(RequestPart requestPart, ParameterErrors parameterErrors) {
      addObjectErrors(errors, parameterErrors.getAllErrors());
    }

    @Override
    public void other(ParameterValidationResult result) {
      addParameterErrors(errors, result);
    }
  }
}

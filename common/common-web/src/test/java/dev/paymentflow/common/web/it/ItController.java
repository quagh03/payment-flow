package dev.paymentflow.common.web.it;

import dev.paymentflow.common.api.ApiError;
import dev.paymentflow.common.api.ApiResponse;
import dev.paymentflow.common.correlation.Correlation;
import dev.paymentflow.common.error.BusinessException;
import dev.paymentflow.common.error.ErrorCode;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.constraints.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class ItController {

  private static final Logger log = LoggerFactory.getLogger(ItController.class);

  @GetMapping("/it/ok")
  public ApiResponse<Echo> ok() {
    log.info("it-ok");
    return ApiResponse.ok(new Echo(Correlation.current()));
  }

  @GetMapping("/it/business")
  public void business() {
    throw new BusinessException(
        ItErrorCode.TEST_UNPROCESSABLE,
        List.of(new ApiError("amount", "must be greater than 0")));
  }

  @GetMapping("/it/business-subclass")
  public void businessSubclass() {
    throw new UnprocessablePayment(
        ItErrorCode.TEST_UNPROCESSABLE,
        List.of(new ApiError("amount", "must be greater than 0")));
  }

  @GetMapping("/it/nested")
  public void nested() {
    throw new IllegalStateException(new BusinessException(ItErrorCode.TEST_UNPROCESSABLE));
  }

  @GetMapping("/it/boom")
  public void boom() {
    throw new IllegalStateException("database password is swordfish");
  }

  @PostMapping("/it/validate")
  public void validate(@Valid @RequestBody ValidateBody body) {
  }

  @GetMapping("/it/constraint")
  public void constraint() {
    try (var factory = Validation.buildDefaultValidatorFactory()) {
      var violations = factory.getValidator().validate(new ConstrainedAmount());
      throw new ConstraintViolationException(violations);
    }
  }

  @GetMapping("/it/required")
  public void required(@RequestParam String amount) {
  }

  @GetMapping("/it/status")
  public void status() {
    throw new ResponseStatusException(HttpStatus.I_AM_A_TEAPOT, "database password is swordfish");
  }

  static class UnprocessablePayment extends BusinessException {
    UnprocessablePayment(ErrorCode errorCode, List<ApiError> errors) {
      super(errorCode, errors);
    }
  }

  static final class ConstrainedAmount {
    @NotNull
    private String amount;
  }
}

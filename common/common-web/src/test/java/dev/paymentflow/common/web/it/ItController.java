package dev.paymentflow.common.web.it;

import dev.paymentflow.common.api.ApiError;
import dev.paymentflow.common.api.ApiResponse;
import dev.paymentflow.common.correlation.Correlation;
import dev.paymentflow.common.error.BusinessException;
import dev.paymentflow.common.error.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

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

  static class UnprocessablePayment extends BusinessException {
    UnprocessablePayment(ErrorCode errorCode, List<ApiError> errors) {
      super(errorCode, errors);
    }
  }
}

package dev.paymentflow.common.error;

import dev.paymentflow.common.api.ApiError;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class BusinessExceptionTest {

  @Test
  void oneArgumentConstructorUsesTheCodeAndAnEmptyList() {
    var exception = new BusinessException(CommonErrorCode.VALIDATION_FAILED);

    assertEquals("VALIDATION_FAILED", exception.getMessage());
    assertEquals(CommonErrorCode.VALIDATION_FAILED, exception.getErrorCode());
    assertEquals(List.of(), exception.getErrors());
  }

  @Test
  void twoArgumentConstructorCopiesTheErrorList() {
    var errors = new ArrayList<ApiError>();
    errors.add(new ApiError("amount", "must be greater than 0"));

    var exception = new BusinessException(CommonErrorCode.VALIDATION_FAILED, errors);
    errors.add(new ApiError("currency", "required"));

    assertEquals(CommonErrorCode.VALIDATION_FAILED, exception.getErrorCode());
    assertEquals(List.of(new ApiError("amount", "must be greater than 0")), exception.getErrors());
  }
}

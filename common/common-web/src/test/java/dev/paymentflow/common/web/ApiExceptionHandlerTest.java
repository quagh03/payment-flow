package dev.paymentflow.common.web;

import org.junit.jupiter.api.Test;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.MethodValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

public class ApiExceptionHandlerTest {

  private final ApiExceptionHandler handler = new ApiExceptionHandler();

  @Test
  void fieldErrorKeepsThePathAndOmitsTheRejectedValue() throws Exception {
    var method = Sample.class.getDeclaredMethod("echo", String.class);
    var binding = new BeanPropertyBindingResult(new Sample(), "sample");
    binding.addError(new FieldError(
        "sample", "address.city", "swordfish", false, new String[] {"NotNull"}, null, null));
    binding.addError(new ObjectError("sample", new String[] {"ValidSample"}, null, "does not match"));

    var response = handler.handleInvalidBody(new MethodArgumentNotValidException(new MethodParameter(method, 0), binding));
    var errors = response.getBody().errors();

    assertEquals("address.city", errors.get(0).field());
    assertEquals("NotNull", errors.get(0).message());
    assertEquals("sample", errors.get(1).field());
    assertEquals("does not match", errors.get(1).message());
    assertFalse(errors.get(0).message().contains("swordfish"));
    assertFalse(errors.get(0).field().contains("swordfish"));
  }

  @Test
  void crossParameterViolationHasANullField() throws Exception {
    var method = Sample.class.getDeclaredMethod("echo", String.class);
    var resolvable = new DefaultMessageSourceResolvable(new String[] {"SameAmount"}, null, null);
    var result = MethodValidationResult.create(new Sample(), method, List.of(), List.of(resolvable));

    var response = handler.handleMethodValidation(new HandlerMethodValidationException(result));
    var error = response.getBody().errors().get(0);

    assertNull(error.field());
    assertEquals("SameAmount", error.message());
  }

  static final class Sample {
    void echo(String value) {
    }
  }
}

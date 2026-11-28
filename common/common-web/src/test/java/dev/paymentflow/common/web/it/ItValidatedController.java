package dev.paymentflow.common.web.it;

import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ItValidatedController {

  @GetMapping("/it/param")
  public void param(@RequestParam(name = "amount", required = false) @NotNull String amount) {
  }
}

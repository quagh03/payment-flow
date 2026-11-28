package dev.paymentflow.common.web.it;

import dev.paymentflow.common.api.ApiResponse;
import dev.paymentflow.common.correlation.Correlation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ItController {

  private static final Logger log = LoggerFactory.getLogger(ItController.class);

  @GetMapping("/it/ok")
  public ApiResponse<Echo> ok() {
    log.info("it-ok");
    return ApiResponse.ok(new Echo(Correlation.current()));
  }
}

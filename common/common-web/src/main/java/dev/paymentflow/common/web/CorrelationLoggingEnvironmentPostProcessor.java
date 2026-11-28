package dev.paymentflow.common.web;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;

public class CorrelationLoggingEnvironmentPostProcessor implements EnvironmentPostProcessor {

  static final String SOURCE_NAME = "paymentflowCorrelationLogging";

  @Override
  public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
    environment.getPropertySources().addLast(new MapPropertySource(
        SOURCE_NAME,
        Map.of("logging.pattern.correlation", "[%X{correlationId:-}] ")));
  }
}

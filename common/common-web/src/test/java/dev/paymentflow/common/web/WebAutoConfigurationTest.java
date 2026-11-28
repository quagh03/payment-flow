package dev.paymentflow.common.web;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.PropertySource;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class WebAutoConfigurationTest {

  private final WebApplicationContextRunner runner = new WebApplicationContextRunner()
      .withConfiguration(AutoConfigurations.of(CommonWebAutoConfiguration.class));

  @Test
  void registersTheThreeBeans() {
    runner.run(context -> {
      assertThat(context).hasSingleBean(CorrelationFilter.class);
      assertThat(context).hasSingleBean(ApiExceptionHandler.class);
      assertThat(context).hasSingleBean(JsonMapperBuilderCustomizer.class);
    });
  }

  @Test
  void skipsTheBeansWhenWebIsDisabled() {
    runner.withPropertyValues("paymentflow.web.enabled=false").run(context -> {
      assertThat(context).hasNotFailed();
      assertThat(context).doesNotHaveBean(CorrelationFilter.class);
      assertThat(context).doesNotHaveBean(ApiExceptionHandler.class);
      assertThat(context).doesNotHaveBean(JsonMapperBuilderCustomizer.class);
    });
  }

  @Test
  void usesTheApplicationCorrelationFilter() {
    runner.withUserConfiguration(UserCorrelationFilterConfiguration.class).run(context -> {
      assertThat(context).hasSingleBean(CorrelationFilter.class);
      assertThat(context.getBean(CorrelationFilter.class))
          .isInstanceOf(UserCorrelationFilterConfiguration.UserCorrelationFilter.class);
    });
  }

  @Test
  void correlationPatternIsTheMdcTokenWithATrailingSpace() {
    var environment = new MockEnvironment();
    new CorrelationLoggingEnvironmentPostProcessor()
        .postProcessEnvironment(environment, new SpringApplication());

    assertEquals("[%X{correlationId:-}] ", environment.getProperty("logging.pattern.correlation"));
    assertEquals(
        CorrelationLoggingEnvironmentPostProcessor.SOURCE_NAME,
        last(environment).getName());
  }

  @Test
  void anApplicationCorrelationPatternWins() {
    var environment = new MockEnvironment();
    environment.setProperty("logging.pattern.correlation", "from-app ");
    new CorrelationLoggingEnvironmentPostProcessor()
        .postProcessEnvironment(environment, new SpringApplication());

    assertEquals("from-app ", environment.getProperty("logging.pattern.correlation"));
    assertEquals(
        "[%X{correlationId:-}] ",
        environment.getPropertySources()
            .get(CorrelationLoggingEnvironmentPostProcessor.SOURCE_NAME)
            .getProperty("logging.pattern.correlation"));
  }

  private static PropertySource<?> last(MockEnvironment environment) {
    return environment.getPropertySources().stream().reduce((first, second) -> second).orElseThrow();
  }

  @Configuration(proxyBeanMethods = false)
  static class UserCorrelationFilterConfiguration {

    @Bean
    CorrelationFilter correlationFilter() {
      return new UserCorrelationFilter();
    }

    static class UserCorrelationFilter extends CorrelationFilter {
    }
  }
}

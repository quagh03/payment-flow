package dev.paymentflow.common.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(prefix = "paymentflow.web", name = "enabled", matchIfMissing = true)
@EnableConfigurationProperties(WebDefaultsProperties.class)
public class CommonWebAutoConfiguration {

  @Bean
  @ConditionalOnMissingBean
  public CorrelationFilter correlationFilter() {
    return new CorrelationFilter();
  }

  @Bean
  @ConditionalOnMissingBean
  public ApiExceptionHandler apiExceptionHandler() {
    return new ApiExceptionHandler();
  }

  @Bean
  @ConditionalOnMissingBean
  public JsonMapperBuilderCustomizer omitNullJsonValues() {
    return builder -> builder.changeDefaultPropertyInclusion(inclusion ->
        inclusion.withValueInclusion(JsonInclude.Include.NON_NULL));
  }
}

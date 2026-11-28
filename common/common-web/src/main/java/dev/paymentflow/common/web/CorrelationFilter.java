package dev.paymentflow.common.web;

import dev.paymentflow.common.correlation.Correlation;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationFilter extends OncePerRequestFilter {

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    // Get correlationId from request if exist
    String incoming = request.getHeader("X-Correlation-Id");
    String id = (incoming != null && !incoming.isBlank())
        ? incoming.trim()
        : UUID.randomUUID().toString();

    try {
      ScopedValue.where(Correlation.ID, id).call(() -> {
        chain.doFilter(request, response);
        return null;
      });
    } catch (ServletException | IOException | RuntimeException exception) {
      throw exception;
    } catch (Exception exception) {
      if (exception.getCause() instanceof ServletException servletException) {
        throw servletException;
      }
      if (exception.getCause() instanceof IOException ioException) {
        throw ioException;
      }
      throw new IllegalStateException(exception);
    }
  }
}

package dev.paymentflow.common.web;

import dev.paymentflow.common.correlation.Correlation;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationFilter extends OncePerRequestFilter {

  private static final int MAX_LENGTH = 128;

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String id = resolve(request.getHeader(Correlation.HEADER));
    response.setHeader(Correlation.HEADER, id);
    MDC.put(Correlation.MDC_KEY, id);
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
    } finally {
      MDC.remove(Correlation.MDC_KEY);
    }
  }

  private static String resolve(String header) {
    if (header == null) {
      return UUID.randomUUID().toString();
    }
    String trimmed = header.trim();
    if (trimmed.isEmpty() || trimmed.length() > MAX_LENGTH || hasIsoControl(trimmed)) {
      return UUID.randomUUID().toString();
    }
    return trimmed;
  }

  private static boolean hasIsoControl(String value) {
    for (int index = 0; index < value.length(); index++) {
      if (Character.isISOControl(value.charAt(index))) {
        return true;
      }
    }
    return false;
  }
}

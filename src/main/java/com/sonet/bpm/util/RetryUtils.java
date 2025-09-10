package com.sonet.bpm.util;

import java.util.concurrent.Callable;
import java.util.function.Predicate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RetryUtils {

  @Value("${bpmTaskId.maxRetries}")
  private String maxRetries;

  @Value("${bpmTaskId.initialDelayMs}")
  private String initialDelayMs;

  public <T> T retry(Callable<T> action, Predicate<T> successCondition, String actionName) {

    int attempt = 0;
    int retry = Integer.parseInt(maxRetries);
    int initialDelay = Integer.parseInt(initialDelayMs);

    while (attempt < retry) {
      attempt++;
      try {
        T result = action.call();

        log.info("🔍 [{}] Attempt {}/{} result: {}", actionName, attempt, retry, result);

        if (successCondition.test(result)) {
          log.info("✅ [{}] Success on attempt {}", actionName, attempt);
          return result;
        }

      } catch (Exception e) {
        log.warn(
            "⚠️ [{}] Exception on attempt {}/{}: {}",
            actionName,
            attempt,
            retry,
            e.getMessage(),
            e);
      }

      if (attempt < retry) {
        try {
          log.info("🔄 [{}] Retrying in {} ms...", actionName, initialDelay);
          Thread.sleep(initialDelay);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          log.error("Retry interrupted for [{}]", actionName, e);
          break;
        }
        initialDelay *= 2; // exponential backoff
      }
    }

    log.error("❌ [{}] Failed after {} attempts", actionName, maxRetries);
    return null;
  }
}

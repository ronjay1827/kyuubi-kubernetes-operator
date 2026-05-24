package com.skhynix.kyuubi.k8s.operator.reconciler;

import java.time.Duration;
import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * ReconcileStep 결과 표현. 다음 step 진행 여부 + 재큐 정책.
 */
@Getter
@AllArgsConstructor
public class ReconcileProgress {
  private final boolean proceed;
  private final boolean completed;
  private final Duration requeueAfter;

  public static ReconcileProgress proceed() {
    return new ReconcileProgress(true, false, null);
  }

  public static ReconcileProgress completeAndDefaultRequeue() {
    return new ReconcileProgress(false, true, Duration.ofSeconds(60));
  }

  public static ReconcileProgress completeAndRequeueAfter(Duration d) {
    return new ReconcileProgress(false, true, d);
  }

  public static ReconcileProgress completeAndNoRequeue() {
    return new ReconcileProgress(false, true, null);
  }

  public Optional<Duration> requeue() {
    return Optional.ofNullable(requeueAfter);
  }
}

package com.skhynix.kyuubi.k8s.operator.reconciler.steps;

import com.skhynix.kyuubi.k8s.operator.KyuubiCluster;
import com.skhynix.kyuubi.k8s.operator.reconciler.ReconcileProgress;
import com.skhynix.kyuubi.k8s.operator.reconciler.ReconcileStep;
import com.skhynix.kyuubi.k8s.operator.spec.KyuubiClusterSpec;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ValidateStep implements ReconcileStep {
  @Override
  public ReconcileProgress reconcile(KyuubiCluster cr) {
    KyuubiClusterSpec s = cr.getSpec();
    if (s == null) {
      log.warn("Spec is null for {}", cr.getMetadata().getName());
      return ReconcileProgress.completeAndNoRequeue();
    }
    if (s.getImage() == null || s.getImage().isBlank()) {
      log.warn("spec.image is required ({})", cr.getMetadata().getName());
      return ReconcileProgress.completeAndNoRequeue();
    }
    if (s.getServiceAccount() == null || s.getServiceAccount().isBlank()) {
      log.warn("spec.serviceAccount is required ({})", cr.getMetadata().getName());
      return ReconcileProgress.completeAndNoRequeue();
    }
    return ReconcileProgress.proceed();
  }
}

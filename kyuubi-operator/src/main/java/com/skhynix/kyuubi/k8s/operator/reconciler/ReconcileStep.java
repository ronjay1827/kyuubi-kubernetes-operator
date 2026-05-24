package com.skhynix.kyuubi.k8s.operator.reconciler;

import com.skhynix.kyuubi.k8s.operator.KyuubiCluster;

/**
 * 단일 reconcile 책임을 표현. Reconciler가 step들을 순서대로 실행한다.
 */
public interface ReconcileStep {
  ReconcileProgress reconcile(KyuubiCluster cr);
}

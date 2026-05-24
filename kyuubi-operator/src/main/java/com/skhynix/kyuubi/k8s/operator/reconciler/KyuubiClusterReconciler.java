package com.skhynix.kyuubi.k8s.operator.reconciler;

import com.skhynix.kyuubi.k8s.operator.KyuubiCluster;
import com.skhynix.kyuubi.k8s.operator.reconciler.steps.ObserveStep;
import com.skhynix.kyuubi.k8s.operator.reconciler.steps.ResourceApplyStep;
import com.skhynix.kyuubi.k8s.operator.reconciler.steps.ValidateStep;
import com.skhynix.kyuubi.k8s.operator.submission.KyuubiClusterSubmissionWorker;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.javaoperatorsdk.operator.api.reconciler.Cleaner;
import io.javaoperatorsdk.operator.api.reconciler.Context;
import io.javaoperatorsdk.operator.api.reconciler.ControllerConfiguration;
import io.javaoperatorsdk.operator.api.reconciler.DeleteControl;
import io.javaoperatorsdk.operator.api.reconciler.Reconciler;
import io.javaoperatorsdk.operator.api.reconciler.UpdateControl;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

/**
 * 메인 reconciler. Step 체인을 순서대로 실행한다. owner reference로 cascade 삭제하므로 Cleaner는 별도 작업 없이 finalizer만 풀어준다.
 */
@Slf4j
@ControllerConfiguration
public class KyuubiClusterReconciler implements Reconciler<KyuubiCluster>, Cleaner<KyuubiCluster> {

  private final List<ReconcileStep> steps;

  public KyuubiClusterReconciler(KubernetesClient client, KyuubiClusterSubmissionWorker worker) {
    this.steps = List.of(
        new ValidateStep(),
        new ResourceApplyStep(client, worker),
        new ObserveStep(client));
  }

  @Override
  public UpdateControl<KyuubiCluster> reconcile(KyuubiCluster cr, Context<KyuubiCluster> context) {
    log.info("Reconcile {}/{}", cr.getMetadata().getNamespace(), cr.getMetadata().getName());
    ReconcileProgress last = ReconcileProgress.proceed();
    for (ReconcileStep step : steps) {
      last = step.reconcile(cr);
      if (!last.isProceed()) break;
    }
    UpdateControl<KyuubiCluster> uc = (cr.getStatus() != null)
        ? UpdateControl.patchStatus(cr) : UpdateControl.<KyuubiCluster>noUpdate();
    return last.requeue().map(d -> uc.rescheduleAfter(d)).orElse(uc);
  }

  @Override
  public DeleteControl cleanup(KyuubiCluster cr, Context<KyuubiCluster> context) {
    log.info("Cleanup {}/{} — owner ref가 cascade 삭제 처리",
        cr.getMetadata().getNamespace(), cr.getMetadata().getName());
    return DeleteControl.defaultDelete();
  }
}

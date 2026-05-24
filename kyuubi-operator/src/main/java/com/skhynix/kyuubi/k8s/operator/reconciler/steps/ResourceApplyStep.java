package com.skhynix.kyuubi.k8s.operator.reconciler.steps;

import com.skhynix.kyuubi.k8s.operator.KyuubiCluster;
import com.skhynix.kyuubi.k8s.operator.reconciler.ReconcileProgress;
import com.skhynix.kyuubi.k8s.operator.reconciler.ReconcileStep;
import com.skhynix.kyuubi.k8s.operator.submission.KyuubiClusterSubmissionWorker;
import io.fabric8.kubernetes.client.KubernetesClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Desired K8s 리소스를 idempotent하게 적용한다. owner reference로 cascade 삭제 보장.
 */
@Slf4j
@RequiredArgsConstructor
public class ResourceApplyStep implements ReconcileStep {

  private final KubernetesClient client;
  private final KyuubiClusterSubmissionWorker worker;

  @Override
  public ReconcileProgress reconcile(KyuubiCluster cr) {
    String ns = cr.getMetadata().getNamespace();
    log.debug("Apply K8s resources for {}/{}", ns, cr.getMetadata().getName());

    client.serviceAccounts().inNamespace(ns).resource(worker.serviceAccount(cr)).createOrReplace();
    client.rbac().roleBindings().inNamespace(ns).resource(worker.engineRoleBinding(cr)).createOrReplace();
    client.configMaps().inNamespace(ns).resource(worker.configMap(cr)).createOrReplace();
    client.services().inNamespace(ns).resource(worker.service(cr)).createOrReplace();
    client.apps().statefulSets().inNamespace(ns).resource(worker.statefulSet(cr)).createOrReplace();

    return ReconcileProgress.proceed();
  }
}

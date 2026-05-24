package com.skhynix.kyuubi.k8s.operator.reconciler.steps;

import com.skhynix.kyuubi.k8s.operator.Constants;
import com.skhynix.kyuubi.k8s.operator.KyuubiCluster;
import com.skhynix.kyuubi.k8s.operator.reconciler.ReconcileProgress;
import com.skhynix.kyuubi.k8s.operator.reconciler.ReconcileStep;
import com.skhynix.kyuubi.k8s.operator.spec.PortsSpec;
import com.skhynix.kyuubi.k8s.operator.status.Endpoints;
import com.skhynix.kyuubi.k8s.operator.status.KyuubiClusterStatus;
import com.skhynix.kyuubi.k8s.operator.status.Phase;
import io.fabric8.kubernetes.api.model.apps.StatefulSet;
import io.fabric8.kubernetes.client.KubernetesClient;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * StatefulSet readyReplicas를 관찰해서 Phase + Endpoints를 status에 반영한다.
 */
@Slf4j
@RequiredArgsConstructor
public class ObserveStep implements ReconcileStep {

  private final KubernetesClient client;

  @Override
  public ReconcileProgress reconcile(KyuubiCluster cr) {
    String name = cr.getMetadata().getName();
    String ns = cr.getMetadata().getNamespace();
    StatefulSet sts = client.apps().statefulSets().inNamespace(ns).withName(name).get();

    int desired = cr.getSpec().getReplicas() != null ? cr.getSpec().getReplicas() : Constants.DEFAULT_REPLICAS;
    int ready = (sts != null && sts.getStatus() != null && sts.getStatus().getReadyReplicas() != null)
        ? sts.getStatus().getReadyReplicas() : 0;

    Phase phase;
    if (desired == 0) phase = Phase.Stopped;
    else if (ready == desired) phase = Phase.Ready;
    else if (ready > 0) phase = Phase.Initializing;
    else phase = Phase.Pending;

    PortsSpec ports = effectivePorts(cr);
    String host = "%s.%s.svc.cluster.local".formatted(name, ns);
    Endpoints endpoints = Endpoints.builder()
        .thrift("jdbc:hive2://%s:%d/;auth=NONE".formatted(host, ports.getThrift()))
        .rest("http://%s:%d/api/v1".formatted(host, ports.getRest()))
        .sparkConnect("sc://%s:%d".formatted(host, ports.getSparkConnect()))
        .build();

    KyuubiClusterStatus status = KyuubiClusterStatus.builder()
        .phase(phase)
        .readyReplicas(ready)
        .endpoints(endpoints)
        .lastReconciledAt(OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))
        .observedGeneration(cr.getMetadata().getGeneration())
        .build();
    cr.setStatus(status);
    log.info("Observed {}/{} phase={} ready={}/{}", ns, name, phase, ready, desired);

    return ReconcileProgress.completeAndDefaultRequeue();
  }

  private PortsSpec effectivePorts(KyuubiCluster cr) {
    PortsSpec p = cr.getSpec().getPorts();
    return new PortsSpec(
        p != null && p.getThrift() != null ? p.getThrift() : Constants.DEFAULT_THRIFT_PORT,
        p != null && p.getRest() != null ? p.getRest() : Constants.DEFAULT_REST_PORT,
        p != null && p.getSparkConnect() != null ? p.getSparkConnect() : Constants.DEFAULT_SPARK_CONNECT_PORT);
  }
}

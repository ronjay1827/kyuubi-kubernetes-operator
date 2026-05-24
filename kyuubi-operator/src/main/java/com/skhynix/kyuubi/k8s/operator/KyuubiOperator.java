package com.skhynix.kyuubi.k8s.operator;

import com.skhynix.kyuubi.k8s.operator.reconciler.KyuubiClusterReconciler;
import com.skhynix.kyuubi.k8s.operator.submission.KyuubiClusterSubmissionWorker;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientBuilder;
import io.javaoperatorsdk.operator.Operator;
import lombok.extern.slf4j.Slf4j;

/**
 * 진입점. JOSDK Operator를 부팅하고 KyuubiClusterReconciler를 등록한다.
 */
@Slf4j
public final class KyuubiOperator {
  private KyuubiOperator() {}

  public static void main(String[] args) {
    log.info("Starting {} v{}", Constants.OPERATOR_NAME, KyuubiOperator.class.getPackage()
        .getImplementationVersion());
    KubernetesClient client = new KubernetesClientBuilder().build();
    KyuubiClusterSubmissionWorker worker = new KyuubiClusterSubmissionWorker();
    Operator operator = new Operator(o -> o.withKubernetesClient(client));
    operator.register(new KyuubiClusterReconciler(client, worker));
    operator.start();
    Runtime.getRuntime().addShutdownHook(new Thread(() -> {
      log.info("Stopping operator");
      operator.stop();
      client.close();
    }));
  }
}

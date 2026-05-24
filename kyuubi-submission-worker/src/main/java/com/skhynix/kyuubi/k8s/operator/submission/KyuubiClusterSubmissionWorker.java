package com.skhynix.kyuubi.k8s.operator.submission;

import com.skhynix.kyuubi.k8s.operator.Constants;
import com.skhynix.kyuubi.k8s.operator.KyuubiCluster;
import com.skhynix.kyuubi.k8s.operator.spec.KyuubiClusterSpec;
import com.skhynix.kyuubi.k8s.operator.spec.PortsSpec;
import io.fabric8.kubernetes.api.model.ConfigMap;
import io.fabric8.kubernetes.api.model.ConfigMapBuilder;
import io.fabric8.kubernetes.api.model.IntOrString;
import io.fabric8.kubernetes.api.model.ObjectMetaBuilder;
import io.fabric8.kubernetes.api.model.OwnerReference;
import io.fabric8.kubernetes.api.model.OwnerReferenceBuilder;
import io.fabric8.kubernetes.api.model.Quantity;
import io.fabric8.kubernetes.api.model.ResourceRequirements;
import io.fabric8.kubernetes.api.model.Service;
import io.fabric8.kubernetes.api.model.ServiceBuilder;
import io.fabric8.kubernetes.api.model.ServicePort;
import io.fabric8.kubernetes.api.model.ServicePortBuilder;
import io.fabric8.kubernetes.api.model.ServiceAccount;
import io.fabric8.kubernetes.api.model.ServiceAccountBuilder;
import io.fabric8.kubernetes.api.model.apps.StatefulSet;
import io.fabric8.kubernetes.api.model.apps.StatefulSetBuilder;
import io.fabric8.kubernetes.api.model.rbac.RoleBinding;
import io.fabric8.kubernetes.api.model.rbac.RoleBindingBuilder;
import io.fabric8.kubernetes.api.model.rbac.RoleRefBuilder;
import io.fabric8.kubernetes.api.model.rbac.SubjectBuilder;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * KyuubiCluster spec을 K8s 리소스 객체로 변환한다. 부수효과(API 호출) 없이 desired state만 생산.
 */
public class KyuubiClusterSubmissionWorker {

  public Map<String, String> labels(KyuubiCluster cr) {
    Map<String, String> labels = new LinkedHashMap<>();
    labels.put(Constants.LABEL_NAME, Constants.COMPONENT_NAME);
    labels.put(Constants.LABEL_INSTANCE, cr.getMetadata().getName());
    labels.put(Constants.LABEL_MANAGED_BY, Constants.OPERATOR_NAME);
    labels.put(Constants.LABEL_KYUUBI_CLUSTER, cr.getMetadata().getName());
    return labels;
  }

  public OwnerReference ownerRef(KyuubiCluster cr) {
    return new OwnerReferenceBuilder()
        .withApiVersion(cr.getApiVersion())
        .withKind(cr.getKind())
        .withName(cr.getMetadata().getName())
        .withUid(cr.getMetadata().getUid())
        .withController(true)
        .withBlockOwnerDeletion(true)
        .build();
  }

  public ConfigMap configMap(KyuubiCluster cr) {
    return new ConfigMapBuilder()
        .withMetadata(metadata(cr, cr.getMetadata().getName() + "-conf"))
        .addToData("kyuubi-defaults.conf", renderDefaults(cr))
        .build();
  }

  public Service service(KyuubiCluster cr) {
    PortsSpec ports = effectivePorts(cr.getSpec());
    List<ServicePort> svcPorts = List.of(
        new ServicePortBuilder().withName("thrift").withPort(ports.getThrift())
            .withTargetPort(new IntOrString(ports.getThrift())).build(),
        new ServicePortBuilder().withName("rest").withPort(ports.getRest())
            .withTargetPort(new IntOrString(ports.getRest())).build(),
        new ServicePortBuilder().withName("sparkconnect").withPort(ports.getSparkConnect())
            .withTargetPort(new IntOrString(ports.getSparkConnect())).build());
    return new ServiceBuilder()
        .withMetadata(metadata(cr, cr.getMetadata().getName()))
        .withNewSpec()
          .withSelector(labels(cr))
          .withPorts(svcPorts)
          .withClusterIP("None")
        .endSpec()
        .build();
  }

  public ServiceAccount serviceAccount(KyuubiCluster cr) {
    String saName = cr.getSpec().getServiceAccount();
    return new ServiceAccountBuilder()
        .withMetadata(metadata(cr, saName))
        .build();
  }

  public RoleBinding engineRoleBinding(KyuubiCluster cr) {
    return new RoleBindingBuilder()
        .withMetadata(metadata(cr, cr.getMetadata().getName() + "-engine"))
        .withSubjects(new SubjectBuilder()
            .withKind("ServiceAccount")
            .withName(cr.getSpec().getServiceAccount())
            .withNamespace(cr.getMetadata().getNamespace())
            .build())
        .withRoleRef(new RoleRefBuilder()
            .withApiGroup("rbac.authorization.k8s.io")
            .withKind("ClusterRole")
            .withName("edit")
            .build())
        .build();
  }

  public StatefulSet statefulSet(KyuubiCluster cr) {
    KyuubiClusterSpec spec = cr.getSpec();
    PortsSpec ports = effectivePorts(spec);
    int replicas = spec.getReplicas() != null ? spec.getReplicas() : Constants.DEFAULT_REPLICAS;
    String name = cr.getMetadata().getName();

    return new StatefulSetBuilder()
        .withMetadata(metadata(cr, name))
        .withNewSpec()
          .withServiceName(name)
          .withReplicas(replicas)
          .withNewSelector().withMatchLabels(labels(cr)).endSelector()
          .withNewTemplate()
            .withNewMetadata().withLabels(labels(cr)).endMetadata()
            .withNewSpec()
              .withServiceAccountName(spec.getServiceAccount())
              .withNodeSelector(spec.getNodeSelector())
              .withImagePullSecrets(spec.getImagePullSecrets())
              .addNewContainer()
                .withName(Constants.COMPONENT_NAME)
                .withImage(spec.getImage())
                .addNewPort().withName("thrift").withContainerPort(ports.getThrift()).endPort()
                .addNewPort().withName("rest").withContainerPort(ports.getRest()).endPort()
                .addNewPort().withName("sparkconnect").withContainerPort(ports.getSparkConnect()).endPort()
                .addNewVolumeMount()
                  .withName("conf").withMountPath("/opt/kyuubi/conf/kyuubi-defaults.conf")
                  .withSubPath("kyuubi-defaults.conf").endVolumeMount()
                .withResources(buildResources(spec))
                .withNewReadinessProbe()
                  .withNewHttpGet().withPort(new IntOrString(ports.getRest()))
                  .withPath("/api/v1/sessions").endHttpGet()
                  .withInitialDelaySeconds(30).withPeriodSeconds(10).withFailureThreshold(6)
                .endReadinessProbe()
              .endContainer()
              .addNewVolume().withName("conf")
                .withNewConfigMap().withName(name + "-conf").endConfigMap().endVolume()
            .endSpec()
          .endTemplate()
        .endSpec()
        .build();
  }

  private PortsSpec effectivePorts(KyuubiClusterSpec spec) {
    PortsSpec p = spec.getPorts();
    return new PortsSpec(
        p != null && p.getThrift() != null ? p.getThrift() : Constants.DEFAULT_THRIFT_PORT,
        p != null && p.getRest() != null ? p.getRest() : Constants.DEFAULT_REST_PORT,
        p != null && p.getSparkConnect() != null ? p.getSparkConnect() : Constants.DEFAULT_SPARK_CONNECT_PORT);
  }

  private io.fabric8.kubernetes.api.model.ObjectMeta metadata(KyuubiCluster cr, String name) {
    return new ObjectMetaBuilder()
        .withName(name)
        .withNamespace(cr.getMetadata().getNamespace())
        .withLabels(labels(cr))
        .withOwnerReferences(ownerRef(cr))
        .build();
  }

  private ResourceRequirements buildResources(KyuubiClusterSpec spec) {
    if (spec.getResources() == null) return null;
    ResourceRequirements rr = new ResourceRequirements();
    rr.setLimits(toQuantity(spec.getResources().getLimits()));
    rr.setRequests(toQuantity(spec.getResources().getRequests()));
    return rr;
  }

  private static Map<String, Quantity> toQuantity(Map<String, String> in) {
    Map<String, Quantity> out = new HashMap<>();
    if (in != null) in.forEach((k, v) -> out.put(k, Quantity.parse(v)));
    return out;
  }

  String renderDefaults(KyuubiCluster cr) {
    KyuubiClusterSpec spec = cr.getSpec();
    PortsSpec ports = effectivePorts(spec);
    StringBuilder sb = new StringBuilder();
    sb.append("kyuubi.frontend.thrift.binary.bind.port=").append(ports.getThrift()).append('\n');
    sb.append("kyuubi.frontend.rest.bind.port=").append(ports.getRest()).append('\n');
    sb.append("kyuubi.frontend.protocols=THRIFT_BINARY,REST\n");
    sb.append("kyuubi.engine.type=SPARK_SQL\n");
    sb.append("kyuubi.engine.share.level=USER\n");
    sb.append("kyuubi.session.engine.startup.timeout=PT10M\n");

    Integer idle = (spec.getAutoStop() != null && spec.getAutoStop().getIdleMinutes() != null)
        ? spec.getAutoStop().getIdleMinutes() : Constants.DEFAULT_IDLE_TIMEOUT_MINUTES;
    sb.append("kyuubi.session.engine.idle.timeout=PT").append(idle).append("M\n");

    if (spec.getAuth() != null && "JWT".equalsIgnoreCase(spec.getAuth().getType())) {
      sb.append("kyuubi.authentication=CUSTOM\n");
      if (spec.getAuth().getJwksUri() != null) {
        sb.append("kyuubi.authentication.jwt.jwks-uri=").append(spec.getAuth().getJwksUri()).append('\n');
      }
    } else {
      sb.append("kyuubi.authentication=NONE\n");
    }

    if (spec.getEngineSpec() != null) {
      if (spec.getEngineSpec().getSparkConf() != null) {
        spec.getEngineSpec().getSparkConf().forEach((k, v) ->
            sb.append(k).append('=').append(v).append('\n'));
      }
      if (spec.getEngineSpec().getDriver() != null) {
        var d = spec.getEngineSpec().getDriver();
        if (d.getCores() != null) sb.append("spark.driver.cores=").append(d.getCores()).append('\n');
        if (d.getMemory() != null) sb.append("spark.driver.memory=").append(d.getMemory()).append('\n');
      }
      if (spec.getEngineSpec().getExecutor() != null) {
        var e = spec.getEngineSpec().getExecutor();
        if (e.getCores() != null) sb.append("spark.executor.cores=").append(e.getCores()).append('\n');
        if (e.getMemory() != null) sb.append("spark.executor.memory=").append(e.getMemory()).append('\n');
        if (e.getInstances() != null) sb.append("spark.executor.instances=").append(e.getInstances()).append('\n');
      }
    }
    return sb.toString();
  }
}

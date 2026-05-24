package com.skhynix.kyuubi.k8s.operator.spec;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.fabric8.kubernetes.api.model.LocalObjectReference;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class KyuubiClusterSpec {
  private String kyuubiVersion;
  private String sparkVersion;
  private String image;
  private List<LocalObjectReference> imagePullSecrets;
  private Integer replicas;
  private String serviceAccount;
  private AutoStopSpec autoStop;
  private PortsSpec ports;
  private EngineSpec engineSpec;
  private ResourceRequirementsSpec resources;
  private Map<String, String> nodeSelector;
  private Map<String, String> labels;
  private Map<String, String> annotations;
  private List<Map<String, Object>> catalogs;
  private AuthSpec auth;
}

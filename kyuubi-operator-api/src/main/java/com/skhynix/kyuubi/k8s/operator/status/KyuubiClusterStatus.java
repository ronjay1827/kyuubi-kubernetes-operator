package com.skhynix.kyuubi.k8s.operator.status;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class KyuubiClusterStatus {
  private Phase phase;
  private Integer readyReplicas;
  private Endpoints endpoints;
  private String lastReconciledAt;
  private Long observedGeneration;
  private List<Condition> conditions;
}

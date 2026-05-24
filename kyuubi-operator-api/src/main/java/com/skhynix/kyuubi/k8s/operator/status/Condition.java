package com.skhynix.kyuubi.k8s.operator.status;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Condition {
  private String type;
  private String status;
  private String reason;
  private String message;
  private String lastTransitionTime;
}

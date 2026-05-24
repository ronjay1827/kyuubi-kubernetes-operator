package com.skhynix.kyuubi.k8s.operator.spec;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResourceRequirementsSpec {
  private Map<String, String> limits;
  private Map<String, String> requests;
}

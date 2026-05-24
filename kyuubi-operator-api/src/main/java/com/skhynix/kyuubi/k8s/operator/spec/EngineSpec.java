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
public class EngineSpec {
  private ResourceShape driver;
  private ResourceShape executor;
  private Map<String, String> sparkConf;
}

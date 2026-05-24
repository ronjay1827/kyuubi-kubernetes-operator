package com.skhynix.kyuubi.k8s.operator.spec;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResourceShape {
  private Integer cores;
  private String memory;
  private Integer instances;
}

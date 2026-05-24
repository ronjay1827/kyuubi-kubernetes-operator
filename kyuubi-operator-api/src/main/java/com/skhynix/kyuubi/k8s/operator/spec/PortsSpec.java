package com.skhynix.kyuubi.k8s.operator.spec;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PortsSpec {
  private Integer thrift;
  private Integer rest;
  private Integer sparkConnect;
}

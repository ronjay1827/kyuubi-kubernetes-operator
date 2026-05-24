package com.skhynix.kyuubi.k8s.operator.status;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Endpoints {
  private String thrift;
  private String rest;
  private String sparkConnect;
}

package com.skhynix.kyuubi.k8s.operator.spec;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthSpec {
  /** NONE, LDAP, KERBEROS, CUSTOM, JWT */
  private String type;
  /** JWT type일 때만 사용 */
  private String jwksUri;
}

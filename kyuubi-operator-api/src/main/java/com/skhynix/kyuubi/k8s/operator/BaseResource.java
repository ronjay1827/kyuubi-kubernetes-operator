package com.skhynix.kyuubi.k8s.operator;

import io.fabric8.kubernetes.api.model.Namespaced;
import io.fabric8.kubernetes.client.CustomResource;

/**
 * 모든 Kyuubi CRD의 공통 상위. CustomResource&lt;Spec, Status&gt;를 직접 상속해 spec/status 타입만 외부에서 결정한다.
 */
public abstract class BaseResource<S, T> extends CustomResource<S, T> implements Namespaced {
  private static final long serialVersionUID = 1L;
}

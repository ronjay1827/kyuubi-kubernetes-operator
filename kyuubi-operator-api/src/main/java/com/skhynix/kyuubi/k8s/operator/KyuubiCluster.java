package com.skhynix.kyuubi.k8s.operator;

import com.skhynix.kyuubi.k8s.operator.spec.KyuubiClusterSpec;
import com.skhynix.kyuubi.k8s.operator.status.KyuubiClusterStatus;
import io.fabric8.kubernetes.model.annotation.Group;
import io.fabric8.kubernetes.model.annotation.ShortNames;
import io.fabric8.kubernetes.model.annotation.Version;

@Group(Constants.API_GROUP)
@Version(Constants.API_VERSION)
@ShortNames("kc")
public class KyuubiCluster extends BaseResource<KyuubiClusterSpec, KyuubiClusterStatus> {
  private static final long serialVersionUID = 1L;
}

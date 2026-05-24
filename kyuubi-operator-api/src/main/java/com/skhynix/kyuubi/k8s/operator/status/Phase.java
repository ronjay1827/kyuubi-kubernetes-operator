package com.skhynix.kyuubi.k8s.operator.status;

public enum Phase {
  Pending,
  Initializing,
  Ready,
  Stopped,
  Failed,
  Terminating
}

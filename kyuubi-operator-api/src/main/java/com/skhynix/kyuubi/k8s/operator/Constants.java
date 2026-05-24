package com.skhynix.kyuubi.k8s.operator;

public final class Constants {
  private Constants() {}

  public static final String API_GROUP = "kyuubi.skhynix.com";
  public static final String API_VERSION = "v1";

  public static final String LABEL_NAME = "app.kubernetes.io/name";
  public static final String LABEL_INSTANCE = "app.kubernetes.io/instance";
  public static final String LABEL_MANAGED_BY = "app.kubernetes.io/managed-by";
  public static final String LABEL_KYUUBI_CLUSTER = API_GROUP + "/cluster";

  public static final String OPERATOR_NAME = "kyuubi-kubernetes-operator";
  public static final String COMPONENT_NAME = "kyuubi";

  public static final int DEFAULT_THRIFT_PORT = 10009;
  public static final int DEFAULT_REST_PORT = 10099;
  public static final int DEFAULT_SPARK_CONNECT_PORT = 15002;
  public static final int DEFAULT_IDLE_TIMEOUT_MINUTES = 30;
  public static final int DEFAULT_REPLICAS = 1;
}

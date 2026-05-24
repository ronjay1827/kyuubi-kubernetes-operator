ARG APP_VERSION=0.0.1-SNAPSHOT

FROM eclipse-temurin:17-jre
ARG APP_VERSION

LABEL org.opencontainers.image.title="kyuubi-kubernetes-operator"
LABEL org.opencontainers.image.version="${APP_VERSION}"
LABEL org.opencontainers.image.licenses="Apache-2.0"

ENV KYUUBI_OPERATOR_HOME=/opt/kyuubi-operator
WORKDIR ${KYUUBI_OPERATOR_HOME}

RUN groupadd --system kyuubi && \
    useradd --system --gid kyuubi --home-dir ${KYUUBI_OPERATOR_HOME} kyuubi && \
    mkdir -p ${KYUUBI_OPERATOR_HOME} && \
    chown kyuubi:kyuubi ${KYUUBI_OPERATOR_HOME}

COPY --chown=kyuubi:kyuubi kyuubi-operator/build/libs/kyuubi-operator-${APP_VERSION}.jar kyuubi-operator.jar

USER kyuubi

ENTRYPOINT ["java", "-jar", "/opt/kyuubi-operator/kyuubi-operator.jar"]

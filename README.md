# kyuubi-kubernetes-operator

Kubernetes Operator for **per-workspace Apache Kyuubi**. Spark Kubernetes Operator(0.7.0) 패턴을 따라 multi-module Gradle 빌드 + ReconcileStep 패턴 + Cleaner finalizer로 구성.

SKT datalake-runtime-service가 Spark/StarRocks cluster와 동일한 UX(CR 기반 생성/관리, autoStop, isolated workspace)로 Kyuubi cluster를 제공할 수 있게 한다.

## 모듈 구조

| 모듈 | 책임 |
|---|---|
| `kyuubi-operator-api` | CRD 모델 (`KyuubiCluster`/Spec/Status), Constants. JOSDK/Spring 의존성 없음 |
| `kyuubi-submission-worker` | `KyuubiClusterSubmissionWorker` — spec을 K8s 리소스 객체로 렌더 (부수효과 없음) |
| `kyuubi-operator` | `KyuubiClusterReconciler` + step 체인(`ValidateStep`→`ResourceApplyStep`→`ObserveStep`) + `Cleaner` |

## 설계 결정

- **per-workspace Kyuubi server**: 사용자 namespace에 dedicated StatefulSet. Spark Kubernetes Operator의 `SparkCluster` 패턴과 동일
- **engine same-namespace**: Kyuubi가 자기 ns에 Spark engine pod spawn. cross-ns RBAC 불필요. operator가 `edit` ClusterRole → SA RoleBinding 자동 생성
- **autoStop**: `spec.autoStop.idleMinutes`가 Kyuubi `kyuubi.session.engine.idle.timeout`로 매핑. engine idle 시 종료
- **stop via replicas=0**: Kyuubi server 자체를 멈추려면 `spec.replicas: 0` (operator가 즉시 반영)
- **owner reference cascade**: CR 삭제 → 5개 리소스 자동 정리. Cleaner는 finalizer 해제만
- **Java 17 + Gradle + JOSDK 5.2 + Fabric8 7.4**: spark-kubernetes-operator 0.7.0과 같은 스택

상세 의사결정 배경: [Confluence 11.06.10](https://confluence.tde.sktelecom.com/pages/viewpage.action?pageId=1055151523)

## 빠른 시작

### Build

```bash
./gradlew clean build
./gradlew buildDockerImage
```

산출물:
- `kyuubi-operator/build/libs/kyuubi-operator-0.0.1-SNAPSHOT.jar` (shadow uber jar)
- `skhynix/kyuubi-kubernetes-operator:0.0.1-SNAPSHOT` Docker image

### Install (Helm)

```bash
# CRD 설치
kubectl apply -f config/crd/kyuubiclusters.kyuubi.skhynix.com.yaml

# Operator 설치
helm install kyuubi-operator ./helm/kyuubi-operator \
  -n kyuubi-system --create-namespace
```

### KyuubiCluster CR 생성

```bash
kubectl apply -f examples/01-namespace.yaml
kubectl apply -f examples/02-kyuubi-minimal.yaml
kubectl get kyuubicluster -n user-demo -w
```

자세한 CR 작성/연결/트러블슈팅: **[docs/cr-creation.md](docs/cr-creation.md)**

## 디렉토리

```
.
├── build-tools/docker/Dockerfile
├── config/
│   └── crd/kyuubiclusters.kyuubi.skhynix.com.yaml
├── dev/                       checkstyle, spotless 설정 (Spark 패턴 차용)
├── docs/cr-creation.md        CR 작성 가이드
├── examples/
│   ├── 01-namespace.yaml
│   ├── 02-kyuubi-minimal.yaml
│   └── 03-kyuubi-full.yaml
├── gradle/libs.versions.toml
├── helm/kyuubi-operator/
├── kyuubi-operator-api/       CRD 모델 모듈
├── kyuubi-operator/           Reconciler 메인 모듈
├── kyuubi-submission-worker/  K8s 리소스 렌더 모듈
├── settings.gradle, build.gradle
├── LICENSE, NOTICE
└── README.md
```

## Reconcile 흐름

```
KyuubiCluster CR event
  → KyuubiClusterReconciler.reconcile()
    1. ValidateStep        — spec.image, spec.serviceAccount 검증
    2. ResourceApplyStep   — SA, RoleBinding, ConfigMap, Service, StatefulSet createOrReplace
    3. ObserveStep         — StatefulSet readyReplicas → Phase + Endpoints 산출 → status.patch
  → 1분 후 재큐

KyuubiCluster CR delete
  → Cleaner.cleanup()
    → ownerReferences가 cascade 처리, finalizer 해제만
```

## 개발 상태

| 항목 | 상태 |
|---|---|
| Gradle 3-module 빌드 | done |
| KyuubiCluster CRD 정의 | done |
| ReconcileStep 패턴 (Validate/Apply/Observe) | done |
| Cleaner finalizer | done |
| Helm chart | done |
| CR 작성 가이드 (docs/cr-creation.md) | done |
| Integration test | TODO |
| Metrics/probe endpoint | TODO |
| Webhook (admission validation) | TODO |

## License

Apache License 2.0

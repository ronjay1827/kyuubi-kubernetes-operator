# KyuubiCluster CR 생성 가이드

이 문서는 `KyuubiCluster` CR을 만들고 검증하는 방법을 단계별로 설명한다.

## 사전 조건

- Kubernetes ≥ 1.27, kubectl, helm
- kyuubi-kubernetes-operator가 클러스터에 설치되어 있음 (`helm install` 후)
- 사용자 namespace 존재

## 1. 가장 간단한 예시 (auth=NONE, Apache 공식 이미지)

```bash
kubectl apply -f examples/01-namespace.yaml
kubectl apply -f examples/02-kyuubi-minimal.yaml
```

`02-kyuubi-minimal.yaml`은 최소 필드만 채운 예시다:
- `image: apache/kyuubi:1.10.3-spark` (Docker Hub 공식)
- `serviceAccount`: operator가 자동 생성
- `auth: type: NONE` (JWT 없이 동작)

operator가 다음을 자동으로 생성:
- `ServiceAccount/demo-kyuubi-sa`
- `RoleBinding/demo-kyuubi-engine` (engine pod 생성 권한)
- `ConfigMap/demo-kyuubi-conf` (`kyuubi-defaults.conf` 렌더)
- `Service/demo-kyuubi` (headless, thrift/rest/sparkConnect 포트)
- `StatefulSet/demo-kyuubi` (replicas=1)

## 2. 상태 확인

```bash
kubectl get kyuubicluster -n user-demo
# NAME          PHASE         READY   VERSION   AGE
# demo-kyuubi   Initializing  0       1.10.3    20s

kubectl describe kyuubicluster demo-kyuubi -n user-demo
# Status:
#   Phase: Ready
#   Ready Replicas: 1
#   Endpoints:
#     Thrift:        jdbc:hive2://demo-kyuubi.user-demo.svc.cluster.local:10009/;auth=NONE
#     Rest:          http://demo-kyuubi.user-demo.svc.cluster.local:10099/api/v1
#     Spark Connect: sc://demo-kyuubi.user-demo.svc.cluster.local:15002
```

`Phase`가 `Ready`로 바뀌면 연결 가능.

## 3. 연결 테스트

### REST API (가장 단순)

```bash
kubectl port-forward -n user-demo svc/demo-kyuubi 10099:10099 &
curl -X POST http://localhost:10099/api/v1/sessions \
  -H "Content-Type: application/json" \
  -d '{"username": "anonymous", "configs": {}}'
```

### Beeline (Thrift JDBC)

```bash
kubectl port-forward -n user-demo svc/demo-kyuubi 10009:10009 &
beeline -u "jdbc:hive2://localhost:10009/" \
  -e "SELECT 1"
```

### Spark Connect (Python)

```python
from pyspark.sql import SparkSession
spark = SparkSession.builder \
    .remote("sc://demo-kyuubi.user-demo.svc.cluster.local:15002") \
    .getOrCreate()
spark.sql("SELECT 1").show()
```

## 4. 운영 환경 예시 (JWT 인증 + 풀스펙)

`examples/03-kyuubi-full.yaml` 참조. 추가로:
- `auth.type: JWT` + `jwksUri`로 Keycloak 연동
- `engineSpec.driver`/`executor`로 Spark 엔진 리소스 지정
- `engineSpec.sparkConf`로 Iceberg/Catalog 등 추가
- `resources.limits`로 cgroup 제한

```bash
kubectl create namespace user-x0172506
kubectl apply -f examples/03-kyuubi-full.yaml
```

## 5. 수정 / 삭제

### Spec 수정

```bash
kubectl edit kyuubicluster demo-kyuubi -n user-demo
# 또는
kubectl apply -f examples/02-kyuubi-minimal.yaml  # idempotent
```

Operator가 1분 이내 변경 감지 후 StatefulSet rolling update.

### autoStop (idle 후 자동 중단)

```yaml
spec:
  autoStop:
    enabled: true
    idleMinutes: 10
```

이 값은 Kyuubi의 `kyuubi.session.engine.idle.timeout`으로 매핑된다. **engine pod**의 idle timeout이지 Kyuubi server 자체는 아니다. Kyuubi server를 정지하려면 `replicas: 0`으로 변경:

```bash
kubectl patch kyuubicluster demo-kyuubi -n user-demo \
  --type=merge -p '{"spec":{"replicas":0}}'
```

### 삭제

```bash
kubectl delete kyuubicluster demo-kyuubi -n user-demo
```

CR이 가진 `ownerReferences` 덕에 ConfigMap/Service/SA/RoleBinding/StatefulSet 모두 cascade 삭제.

## 6. Spec 필드 레퍼런스

| 필드 | 타입 | 기본 | 설명 |
|---|---|---|---|
| `image` | string | 필수 | Kyuubi 이미지 (Spark engine 포함된 이미지 권장) |
| `serviceAccount` | string | 필수 | engine pod이 사용할 SA. 같은 ns에 자동 생성 + `edit` ClusterRole 바인딩 |
| `kyuubiVersion` | string | 정보용 | label/audit 목적 |
| `sparkVersion` | string | 정보용 | label/audit 목적 |
| `replicas` | int | 1 | StatefulSet replicas. 0 = stop |
| `autoStop.enabled` | bool | true | engine idle timeout 활성화 |
| `autoStop.idleMinutes` | int | 30 | engine idle 시 자동 종료 분 |
| `ports.thrift` | int | 10009 | Hive Thrift JDBC |
| `ports.rest` | int | 10099 | Kyuubi REST API v1 |
| `ports.sparkConnect` | int | 15002 | Spark Connect gRPC |
| `engineSpec.driver.{cores,memory}` | - | - | Spark engine driver |
| `engineSpec.executor.{cores,memory,instances}` | - | - | Spark engine executors |
| `engineSpec.sparkConf` | map | - | 추가 spark.* conf (kyuubi-defaults.conf에 그대로 주입) |
| `resources.{limits,requests}` | map | - | Kyuubi server container 리소스 |
| `nodeSelector` | map | - | StatefulSet pod placement |
| `auth.type` | enum | NONE | NONE, LDAP, KERBEROS, CUSTOM, JWT |
| `auth.jwksUri` | string | - | JWT 타입에서만 사용 |
| `catalogs` | array | - | 사용자 정의 catalog (현재 reserved, operator는 통과만) |

## 7. 트러블슈팅

### Pod이 `ImagePullBackOff`
- `image` 경로/태그 확인. 사설 레지스트리면 `imagePullSecrets` 지정.

### Pod이 `CrashLoopBackOff`
- `kubectl logs -n user-demo demo-kyuubi-0` 로 Kyuubi 부팅 로그 확인
- ConfigMap 내용 확인: `kubectl get cm demo-kyuubi-conf -n user-demo -o yaml`

### Phase가 계속 `Initializing`
- StatefulSet readiness probe (`/api/v1/sessions` HTTP 200) 통과 못 함
- Kyuubi 부팅 시간이 30초 이상이면 deployment의 `initialDelaySeconds`/`failureThreshold` 조정 필요 (현재 30s/6 = 90초 grace)

### Engine pod 생성 실패 (RBAC)
- `RoleBinding/{name}-engine`이 SA를 `edit` ClusterRole에 매핑하므로 같은 ns에서는 OK
- cross-namespace engine spawn은 별도 RoleBinding 필요

### Operator가 CR을 감지 못 함
- `kubectl logs -n kyuubi-system deploy/kyuubi-operator` 로 reconciler 로그 확인
- ClusterRole이 `kyuubiclusters` 리소스에 watch 권한 가지는지 확인

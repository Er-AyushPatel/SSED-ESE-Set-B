# SSED ESE Set B (AI316B) — Final Verification & Marking Audit

**Project:** Online Food Ordering System ("Campus Eats")  
**Student Name:** Ayush Patel  
**University Roll Number:** 202401100400065  
**Fork Repository:** https://github.com/Er-AyushPatel/SSED-ESE-Set-B  
**Upstream Instructor Repository:** https://github.com/atindeRR/SSED-ESE-Set-B  
**Pull Request URL:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/49  
**Cluster:** Minikube `v1.39.0` (profile `food-ordering`, Kubernetes `v1.37.0`)

---

## Q1 Audit — Containerization and Kubernetes Deployment (50 Marks)

| Requirement | Status | Supporting Evidence |
|---|---|---|
| Angular multi-stage Dockerfile | PASS | [frontend/Dockerfile](frontend/Dockerfile) (`node:20-alpine` -> `nginx:1.27-alpine`, serving `dist/food-ui/browser`) |
| Spring Boot multi-stage Dockerfile | PASS | [backend/Dockerfile](backend/Dockerfile) (`maven:3.9.9-eclipse-temurin-17-alpine` -> `eclipse-temurin:17-jre-alpine`, non-root `appuser`) |
| Successful image builds | PASS | Both images built with exit code `0` ([docker-build-and-push-evidence.txt](screenshots/q1/docker-build-and-push-evidence.txt)) |
| Versioned image tags | PASS | `ayushpatel03/food-ordering-frontend:1.0.0` and `ayushpatel03/food-ordering-backend:1.0.0` |
| Successful registry pushes | PASS | Pushed to Docker Hub (`docker manifest inspect` verified remote OCI digests) |
| `food-ordering` namespace | PASS | [k8s/00-namespace.yaml](k8s/00-namespace.yaml) |
| Frontend, backend, and MySQL Deployments | PASS | [k8s/04-database.yaml](k8s/04-database.yaml), [k8s/05-backend.yaml](k8s/05-backend.yaml), [k8s/06-frontend.yaml](k8s/06-frontend.yaml); all `1/1 Running` (`0` restarts) |
| Backend and MySQL ClusterIP Services | PASS | `service/backend` (`ClusterIP :8080`) and `service/mysql` (`ClusterIP :3306`) with matching endpoints |
| Working frontend exposure | PASS | `service/frontend` (`NodePort 80:30080`) + `kubectl port-forward` on `http://127.0.0.1:8088/` + validated [k8s/07-ingress.yaml](k8s/07-ingress.yaml) |
| ConfigMap | PASS | [k8s/01-configmap.yaml](k8s/01-configmap.yaml) (`food-config`) |
| Secret | PASS | Template [k8s/02-secret.yaml](k8s/02-secret.yaml) + runtime generator [scripts/create-k8s-secret.sh](scripts/create-k8s-secret.sh); no real secrets committed |
| MySQL PVC | PASS | [k8s/03-database-pvc.yaml](k8s/03-database-pvc.yaml) (`mysql-pvc` `Bound`, `1Gi`, `RWO`, `standard` StorageClass) |
| Frontend resource requests and limits | PASS | `50m/64Mi` requests, `200m/128Mi` limits in [k8s/06-frontend.yaml](k8s/06-frontend.yaml) |
| Backend resource requests and limits | PASS | `150m/384Mi` requests, `500m/768Mi` limits in [k8s/05-backend.yaml](k8s/05-backend.yaml) |
| Backend readiness probe | PASS | `readinessProbe` on `/health:8080` in [k8s/05-backend.yaml](k8s/05-backend.yaml) |
| Backend liveness probe | PASS | `livenessProbe` (+ `startupProbe`) on `/health:8080` in [k8s/05-backend.yaml](k8s/05-backend.yaml) |
| MySQL Service DNS connectivity | PASS | `jdbc:mysql://mysql:3306/food` verified in backend HikariCP logs and live queries |
| Successful menu retrieval | PASS | `GET /api/menu` returned 3 seeded MySQL items in API & Angular UI ([05-frontend-menu.png](screenshots/q1/05-frontend-menu.png)) |
| Successful demo order | PASS | `POST /api/orders` persisted `FOOD-1797583241010`, `FOOD-1797583768952` in MySQL ([06-frontend-order-placed.png](screenshots/q1/06-frontend-order-placed.png), [mysql-persistence-evidence.txt](screenshots/q1/mysql-persistence-evidence.txt)) |
| Actual deployment evidence | PASS | [k8s-deployment-evidence.txt](screenshots/q1/k8s-deployment-evidence.txt) & `screenshots/q1/` |
| Complete documentation | PASS | [README.md](README.md) |

---

## Q2 Audit — Performance Monitoring, Dashboarding and Alerting (50 Marks)

| Requirement | Status | Supporting Evidence |
|---|---|---|
| Actuator enabled | PASS | `spring-boot-starter-actuator` in [backend/pom.xml](backend/pom.xml), `management.endpoints.web.exposure.include=health,info,prometheus` |
| Micrometer Prometheus registry enabled | PASS | `micrometer-registry-prometheus` in [backend/pom.xml](backend/pom.xml) |
| Working `/actuator/prometheus` endpoint | PASS | Verified HTTP 200 at `http://127.0.0.1:8088/actuator/prometheus` ([01-actuator-prometheus.png](screenshots/q2/01-actuator-prometheus.png)) |
| Actual HTTP count metrics | PASS | `http_server_requests_seconds_count` observed for `/api/menu`, `/api/orders`, `/health`, `/actuator/prometheus` |
| Actual latency histogram buckets | PASS | `http_server_requests_seconds_bucket` (including `le="1.0"`) enabled via `percentiles-histogram` & `slo` |
| Prometheus scrape configuration | PASS | [prometheus/prometheus.yml](prometheus/prometheus.yml) & [monitoring/prometheus/prometheus-k8s.yaml](monitoring/prometheus/prometheus-k8s.yaml) scraping `backend.food-ordering.svc.cluster.local:8080` every `10s` |
| Backend target `UP` | PASS | `food-ordering-spring` target `UP` in Prometheus ([02-prometheus-targets.png](screenshots/q2/02-prometheus-targets.png)) |
| Three mandatory PromQL queries executed | PASS | Executed against live Prometheus (`0.59 req/s`, `0.046s` P95, `[]` 5xx) ([promql-baseline-results.json](screenshots/q2/promql-baseline-results.json)) |
| Query interpretations documented | PASS | Documented in [README.md](README.md) Section 8.3 & screenshots `03`–`05` |
| Working Grafana datasource | PASS | Provisioned `Prometheus` datasource (`http://prometheus.monitoring.svc.cluster.local:9090`), health `OK` |
| Exact dashboard title | PASS | `Food Ordering Application Performance` (`uid: food-ordering-perf`) |
| Four meaningful dashboard panels | PASS | Request Rate, P95 Latency, 5xx Rate, and `Backend Scrape Availability` (`up`, documenting missing `kube-state-metrics`) ([06-grafana-dashboard-normal.png](screenshots/q2/06-grafana-dashboard-normal.png)) |
| Actual Grafana dashboard JSON exported | PASS | [monitoring/grafana/dashboards/food-ordering-performance.json](monitoring/grafana/dashboards/food-ordering-performance.json) |
| Grafana-managed latency alert | PASS | `Food Ordering - High P95 Response Latency` in [monitoring/grafana/provisioning/alerting/latency-alert.yaml](monitoring/grafana/provisioning/alerting/latency-alert.yaml) |
| Threshold greater than 1 second | PASS | `$A > 1` in condition `C` |
| Two-minute pending period | PASS | `for: 2m` |
| Minimum-traffic protection | PASS | `$B >= 0.1` on `http_server_requests_seconds_count{job="food-ordering-spring",uri!~"/actuator.*\|/health"}` |
| Evaluation interval | PASS | `interval: 20s` |
| Controlled alert demonstration | PASS | `DEMO_LATENCY_ENABLED=true` + `/api/menu?delayMs=1400` observed `Normal` (`07`) -> `Pending` (`08`, `1.37s`) -> `Firing` (`09`, `1.42s`) -> restored `DEMO_LATENCY_ENABLED=false` ([alert-demonstration-evidence.json](screenshots/q2/alert-demonstration-evidence.json)) |
| Genuine screenshots and evidence | PASS | `screenshots/q1/` and `screenshots/q2/` |

---

## Submission Audit

| Requirement | Status | Notes |
|---|---|---|
| Correct forked repository | PASS | `https://github.com/Er-AyushPatel/SSED-ESE-Set-B` forked from `https://github.com/atindeRR/SSED-ESE-Set-B` |
| All implementation files committed | PASS | Meaningful commits on `master` (`4c70199`, `2133dbc`, `43caae2`, `79da04b`) |
| Changes pushed | PASS | Pushed to `origin/master` (`Er-AyushPatel/SSED-ESE-Set-B`) |
| Valid Pull Request created | PASS | Open PR `#49`: https://github.com/atindeRR/SSED-ESE-Set-B/pull/49 (`Er-AyushPatel:master` -> `atindeRR:master`) |
| `README.md` completed | PASS | [README.md](README.md) |
| Evidence saved | PASS | `screenshots/q1/` and `screenshots/q2/` |
| No sensitive credentials committed | PASS | Secrets generated at runtime; placeholder templates only in Git |

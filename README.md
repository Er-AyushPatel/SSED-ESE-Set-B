# Online Food Ordering System — SSED ESE Set B (AI316B)

Containerized full-stack **Online Food Ordering System** ("Campus Eats") deployed on Kubernetes with Prometheus metrics scraping, Grafana performance dashboards, and Grafana-managed latency alerting.

---

## 1. Overview

The application lets customers browse a food menu, select menu items, and submit demo orders backed by persistent MySQL storage:

- **Frontend:** Angular 18 standalone SPA (`frontend/`) served by Nginx (`nginx:1.27-alpine`), which serves static assets and reverse-proxies `/api/`, `/health`, and `/actuator/` to the backend Kubernetes Service (`http://backend:8080`).
- **Backend:** Java 17 / Spring Boot 3.3.5 REST API (`backend/`) using `spring-boot-starter-jdbc` + `mysql-connector-j`, Spring Boot Actuator, and Micrometer Prometheus registry.
- **Database:** MySQL 8.4 (`mysql` Deployment + ClusterIP Service + `mysql-pvc` `PersistentVolumeClaim`).
- **Monitoring & Alerting:** Prometheus (`prom/prometheus:v3.2.1`) and Grafana (`grafana/grafana:11.6.0`) deployed in the `monitoring` namespace with automated datasource, dashboard, and alert rule provisioning.

---

## 2. Architecture

```text
+-----------------------+
|   User / Browser      |
| http://127.0.0.1:8088 |
+-----------+-----------+
            | kubectl port-forward (svc/frontend 8088:80) / NodePort 30080
            v
+---------------------------------------------------------------+
| Kubernetes Namespace: food-ordering                           |
|                                                               |
|  +-------------------------+      /api/, /health, /actuator/  |
|  | Frontend Service        | ---------------------------------+
|  | (NodePort :30080)       |                                  |
|  | Nginx + Angular 18 SPA  |                                  v
|  +-------------------------+        +-----------------------+ |
|                                     | Backend Service       | |
|                                     | (ClusterIP :8080)     | |
|                                     | Spring Boot 3.3.5     | |
|                                     +-----------+-----------+ |
|                                                 | Service DNS |
|                                                 | mysql:3306  |
|                                                 v             |
|                                     +-----------------------+ |
|                                     | MySQL Service         | |
|                                     | (ClusterIP :3306)     | |
|                                     | MySQL 8.4 + PVC (1Gi) | |
|                                     +-----------------------+ |
+---------------------------------------------------------------+
            ^
            | Scrapes /actuator/prometheus every 10s
            | Target: backend.food-ordering.svc.cluster.local:8080
+-----------+---------------------------------------------------+
| Kubernetes Namespace: monitoring                              |
|                                                               |
|  +-----------------------+     PromQL     +-----------------+ |
|  | Prometheus (:9090)    | <------------- | Grafana (:3000) | |
|  | NodePort :30090       |                | NodePort :30300 | |
|  +-----------------------+                | Dashboard +     | |
|                                           | Latency Alert   | |
|                                           +-----------------+ |
+---------------------------------------------------------------+
```

---

## 3. Technologies Used

- **Frontend:** Angular `^18.2.0`, TypeScript `~5.5.4`, Nginx `1.27-alpine`
- **Backend:** Java 17 (`eclipse-temurin:17-jre-alpine`), Spring Boot `3.3.5`, Maven `3.9.9`, Spring Boot Actuator, Micrometer Prometheus Registry
- **Database:** MySQL `8.4`
- **Containerization & Orchestration:** Docker, Kubernetes (`Minikube v1.39.0` / Kubernetes `v1.37.0`)
- **Observability:** Prometheus `v3.2.1`, Grafana `11.6.0`

---

## 4. Repository Structure

```text
SSED-ESE-Set-B/
├── backend/
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── pom.xml
│   └── src/main/...
├── frontend/
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── nginx.conf
│   ├── package.json
│   ├── package-lock.json
│   └── src/...
├── k8s/
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secret.yaml          # Template placeholder only (no real secrets)
│   ├── 03-database-pvc.yaml
│   ├── 04-database.yaml
│   ├── 05-backend.yaml
│   ├── 06-frontend.yaml
│   └── 07-ingress.yaml
├── monitoring/
│   ├── prometheus/
│   │   └── prometheus-k8s.yaml
│   └── grafana/
│       ├── grafana-k8s.yaml
│       ├── dashboards/
│       │   └── food-ordering-performance.json
│       └── provisioning/
│           ├── alerting/latency-alert.yaml
│           ├── dashboards/dashboards.yaml
│           └── datasources/prometheus.yaml
├── prometheus/
│   └── prometheus.yml
├── scripts/
│   ├── create-k8s-secret.sh
│   ├── create-monitoring-secret.sh
│   ├── deploy-monitoring.sh
│   └── generate-traffic.ps1
├── screenshots/
│   ├── q1/
│   └── q2/
├── docker-compose.yml
├── README.md
└── SUBMISSION.md
```

---

## 5. Prerequisites

- Docker Desktop / Docker Engine and an authenticated Docker Hub account (`ayushpatel03`)
- Kubernetes cluster (Minikube `v1.39.0`, Kubernetes `v1.37.0`, `storage-provisioner` + `default-storageclass` enabled)
- `kubectl` CLI configured for the target cluster
- PowerShell / Bash / `curl`

---

## 6. Docker Builds & Registry Links (Q1 Part A)

Both images use multi-stage `Dockerfile` builds:

- **Backend ([backend/Dockerfile](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/backend/Dockerfile)):** `maven:3.9.9-eclipse-temurin-17-alpine` build stage -> `eclipse-temurin:17-jre-alpine` non-root runtime stage (`appuser`).
- **Frontend ([frontend/Dockerfile](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/frontend/Dockerfile)):** `node:20-alpine` (`npm ci` + `ng build --configuration=production` outputting to `dist/food-ui/browser`) -> `nginx:1.27-alpine` runtime stage with [frontend/nginx.conf](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/frontend/nginx.conf).

```bash
# Build images
docker build -t ayushpatel03/food-ordering-backend:1.0.0 ./backend
docker build -t ayushpatel03/food-ordering-frontend:1.0.0 ./frontend

# Push to Docker Hub
docker push ayushpatel03/food-ordering-backend:1.0.0
docker push ayushpatel03/food-ordering-frontend:1.0.0
```

| Component | Image Tag | Registry Link |
|---|---|---|
| Frontend | `ayushpatel03/food-ordering-frontend:1.0.0` | https://hub.docker.com/r/ayushpatel03/food-ordering-frontend |
| Backend | `ayushpatel03/food-ordering-backend:1.0.0` | https://hub.docker.com/r/ayushpatel03/food-ordering-backend |

---

## 7. Kubernetes Deployment (Q1 Part B)

### 7.1 ConfigMap, Secret, and MySQL Persistence

- **ConfigMap ([k8s/01-configmap.yaml](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/k8s/01-configmap.yaml)):** Supplies `MYSQL_HOST=mysql`, `MYSQL_PORT=3306`, `MYSQL_DATABASE=food`, `SERVER_PORT=8080`, `SPRING_DATASOURCE_URL`, and `DEMO_LATENCY_ENABLED=false`.
- **Secret ([k8s/02-secret.yaml](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/k8s/02-secret.yaml) & [scripts/create-k8s-secret.sh](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/scripts/create-k8s-secret.sh)):** Real credentials are never committed to Git. `create-k8s-secret.sh` generates strong runtime credentials and applies `mysql-secret` in `food-ordering`.
- **PVC ([k8s/03-database-pvc.yaml](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/k8s/03-database-pvc.yaml)):** Claims `1Gi` (`ReadWriteOnce`) using the cluster's default `standard` StorageClass (`k8s.io/minikube-hostpath`) and mounts at `/var/lib/mysql`.

### 7.2 Deploy Commands

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
./scripts/create-k8s-secret.sh
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml

kubectl rollout status deployment/mysql -n food-ordering --timeout=240s
kubectl rollout status deployment/backend -n food-ordering --timeout=240s
kubectl rollout status deployment/frontend -n food-ordering --timeout=240s
```

### 7.3 Verification & Application URL

```bash
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
```

Expose the frontend locally via port-forwarding (port `8080` is occupied on this host by Oracle `TNSLSNR`, so local port `8088` is used; note that `localhost` / `127.0.0.1` URLs are accessible on the local examination machine rather than publicly hosted):

```bash
kubectl port-forward -n food-ordering svc/frontend --address 0.0.0.0 8088:80
```

- **Application URL:** `http://127.0.0.1:8088/` (or NodePort `:30080` via `minikube service frontend -p food-ordering -n food-ordering --url`)
- **Health check:** `curl -s http://127.0.0.1:8088/health` -> `{"status":"ok","database":"up"}`
- **Retrieve menu:** `curl -s http://127.0.0.1:8088/api/menu`
- **Submit demo order:**
  ```bash
  curl -s -X POST http://127.0.0.1:8088/api/orders \
    -H "Content-Type: application/json" \
    -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
  ```
- **Verify MySQL persistence:** `curl -s http://127.0.0.1:8088/api/orders`

---

## 8. Monitoring, Dashboarding & Alerting (Q2)

### 8.1 Spring Boot Actuator & Micrometer Metrics

[backend/src/main/resources/application.properties](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/backend/src/main/resources/application.properties) enables `/actuator/prometheus` and HTTP request latency histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true` and explicit SLO boundaries including `1s`).

- **Metrics endpoint:** `http://127.0.0.1:8088/actuator/prometheus` (in-cluster: `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`)

### 8.2 Deploy Prometheus & Grafana

```bash
./scripts/deploy-monitoring.sh
```

Port-forward Prometheus and Grafana for local browser access:

```bash
kubectl port-forward -n monitoring svc/prometheus --address 0.0.0.0 9090:9090
kubectl port-forward -n monitoring svc/grafana --address 0.0.0.0 3000:3000
```

- **Prometheus URL:** `http://127.0.0.1:9090` (Targets page: `http://127.0.0.1:9090/targets`, showing `food-ordering-spring` `UP`)
- **Prometheus Config:** [prometheus/prometheus.yml](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/prometheus/prometheus.yml) and [monitoring/prometheus/prometheus-k8s.yaml](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/monitoring/prometheus/prometheus-k8s.yaml)
- **Grafana URL:** `http://127.0.0.1:3000`
- **Grafana Datasource:** Provisioned at [monitoring/grafana/provisioning/datasources/prometheus.yaml](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/monitoring/grafana/provisioning/datasources/prometheus.yaml) (`http://prometheus.monitoring.svc.cluster.local:9090`)
- **Dashboard JSON Export:** [monitoring/grafana/dashboards/food-ordering-performance.json](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/monitoring/grafana/dashboards/food-ordering-performance.json) (Title: `Food Ordering Application Performance`)

### 8.3 Mandatory PromQL Queries

1. **HTTP request rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Calculates the total HTTP requests per second handled across all endpoints over a 5-minute sliding rate window.

2. **95th percentile HTTP response latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates Micrometer latency histogram buckets across all series by `le` over 5 minutes and estimates the 95th percentile response time in seconds.

3. **HTTP 5xx response rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Calculates the rate of HTTP 5xx server error responses per second. When zero 5xx errors have occurred, Prometheus returns an empty vector (`[]`); the Grafana dashboard panel uses `or (max(up{job="food-ordering-spring"}) == 1) * 0` so a healthy zero-error state renders cleanly as `0 req/s`.

### 8.4 Grafana Alert Rule & Controlled Demonstration

- **Alert Provisioning File:** [monitoring/grafana/provisioning/alerting/latency-alert.yaml](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/monitoring/grafana/provisioning/alerting/latency-alert.yaml)
- **Rule Name:** `Food Ordering - High P95 Response Latency`
- **Evaluation Interval:** `20s` | **Pending Period (`for`):** `2m`
- **Condition:** P95 HTTP latency (`$A`) > `1` second **AND** application API traffic rate (`$B`, excluding `/actuator.*` and `/health`) >= `0.1` req/s. This minimum-traffic gate prevents false alerts during idle periods when only Kubernetes health probes or Prometheus scrapes occur.

**Controlled Demonstration Steps:**
```bash
# 1. Temporarily enable bounded demo latency mode on backend
kubectl set env deployment/backend -n food-ordering DEMO_LATENCY_ENABLED=true
kubectl rollout status deployment/backend -n food-ordering --timeout=120s

# 2. Send controlled slow requests (>1s) via /api/menu?delayMs=1400 for ~3 minutes
# 3. Observe Grafana alert transition: Normal -> Pending -> Firing (after 2m)

# 4. Restore normal application behavior
kubectl set env deployment/backend -n food-ordering DEMO_LATENCY_ENABLED=false
kubectl rollout status deployment/backend -n food-ordering --timeout=120s
```

---

## 9. Evidence & Screenshots

- [screenshots/q1/](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/screenshots/q1): Kubernetes deployment/PVC/endpoint outputs, MySQL persistence evidence, and browser screenshots of the Campus Eats menu and order confirmation.
- [screenshots/q2/](file:///C:/Users/ayush/.gemini/antigravity/scratch/SSED-ESE-Set-B/screenshots/q2): `/actuator/prometheus` output, Prometheus Targets `UP` screenshot, all three PromQL query screenshots + JSON outputs, Grafana dashboard screenshots (normal & latency spike), and Grafana alert rule progression (`Normal` -> `Pending` -> `Firing`).

---

## 10. Known Limitations

- **`kube-state-metrics` not installed:** The Minikube cluster does not run `kube-state-metrics`, so Panel 4 (`Backend Scrape Availability`) displays Prometheus `up{job="food-ordering-spring"}` target availability rather than Kubernetes Pod readiness, and is explicitly labeled as such per the Examiner Notes.
- **Ingress controller not enabled:** `k8s/07-ingress.yaml` is included and validated, while live access uses `NodePort` (`30080`) and `kubectl port-forward` (`127.0.0.1:8088`).
- **Local port bindings on Windows:** Host port `8080` is occupied by Oracle `TNSLSNR` and `3306` by local `mysqld`; `kubectl port-forward` binds `8088`, `9090`, and `3000` on `127.0.0.1`.

---

## 11. Safe Cleanup

To remove only the Set B deployment and monitoring namespaces without affecting other clusters or projects:

```bash
kubectl delete namespace food-ordering monitoring
```

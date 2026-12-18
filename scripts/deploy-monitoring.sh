#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

kubectl apply -f "$ROOT_DIR/monitoring/prometheus/prometheus-k8s.yaml"

"$SCRIPT_DIR/create-monitoring-secret.sh"

kubectl create configmap grafana-datasources \
  --namespace=monitoring \
  --from-file=prometheus.yaml="$ROOT_DIR/monitoring/grafana/provisioning/datasources/prometheus.yaml" \
  --dry-run=client -o yaml | kubectl apply -f -

kubectl create configmap grafana-dashboards-provider \
  --namespace=monitoring \
  --from-file=dashboards.yaml="$ROOT_DIR/monitoring/grafana/provisioning/dashboards/dashboards.yaml" \
  --dry-run=client -o yaml | kubectl apply -f -

kubectl create configmap grafana-dashboards-json \
  --namespace=monitoring \
  --from-file=food-ordering-performance.json="$ROOT_DIR/monitoring/grafana/dashboards/food-ordering-performance.json" \
  --dry-run=client -o yaml | kubectl apply -f -

kubectl create configmap grafana-alerting \
  --namespace=monitoring \
  --from-file=latency-alert.yaml="$ROOT_DIR/monitoring/grafana/provisioning/alerting/latency-alert.yaml" \
  --dry-run=client -o yaml | kubectl apply -f -

kubectl apply -f "$ROOT_DIR/monitoring/grafana/grafana-k8s.yaml"

kubectl rollout status deployment/prometheus -n monitoring --timeout=180s
kubectl rollout status deployment/grafana -n monitoring --timeout=180s
kubectl get pods,svc -n monitoring

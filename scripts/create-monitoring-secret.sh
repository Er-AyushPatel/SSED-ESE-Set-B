#!/usr/bin/env bash
set -euo pipefail

NAMESPACE="${NAMESPACE:-monitoring}"
GRAFANA_USER="${GRAFANA_USER:-admin}"
GRAFANA_PASSWORD="${GRAFANA_PASSWORD:-$(openssl rand -base64 16 | tr -dc 'A-Za-z0-9' | head -c 18)}"

kubectl create namespace "$NAMESPACE" --dry-run=client -o yaml | kubectl apply -f -

kubectl create secret generic grafana-admin-secret \
  --namespace="$NAMESPACE" \
  --from-literal=GF_SECURITY_ADMIN_USER="$GRAFANA_USER" \
  --from-literal=GF_SECURITY_ADMIN_PASSWORD="$GRAFANA_PASSWORD" \
  --dry-run=client -o yaml | kubectl apply -f -

echo "Secret grafana-admin-secret applied in namespace $NAMESPACE (password not printed)."

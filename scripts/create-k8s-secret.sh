#!/usr/bin/env bash
set -euo pipefail

NAMESPACE="${NAMESPACE:-food-ordering}"
MYSQL_USER="${MYSQL_USER:-food}"
MYSQL_PASSWORD="${MYSQL_PASSWORD:-$(openssl rand -base64 18 | tr -dc 'A-Za-z0-9' | head -c 20)}"
MYSQL_ROOT_PASSWORD="${MYSQL_ROOT_PASSWORD:-$(openssl rand -base64 24 | tr -dc 'A-Za-z0-9' | head -c 24)}"

kubectl create namespace "$NAMESPACE" --dry-run=client -o yaml | kubectl apply -f -

kubectl create secret generic mysql-secret \
  --namespace="$NAMESPACE" \
  --from-literal=MYSQL_USER="$MYSQL_USER" \
  --from-literal=MYSQL_PASSWORD="$MYSQL_PASSWORD" \
  --from-literal=MYSQL_ROOT_PASSWORD="$MYSQL_ROOT_PASSWORD" \
  --dry-run=client -o yaml | kubectl apply -f -

echo "Secret mysql-secret applied in namespace $NAMESPACE (values not printed)."

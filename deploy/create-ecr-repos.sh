#!/bin/sh
# Run once in the account that stores the images (account 4). Repositories that already exist are left as they are.
set -eu
for name in \
  shield-discovery-server \
  shield-api-gateway \
  shield-policy-service \
  shield-claims-intake-service \
  shield-claims-record-service \
  shield-claims-status-service \
  shield-damage-assessment-service \
  shield-notification-service
do
  aws ecr describe-repositories --repository-names "$name" >/dev/null 2>&1 \
    || aws ecr create-repository --repository-name "$name" >/dev/null
  echo "ready $name"
done

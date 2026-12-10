#!/bin/sh
set -eu
awslocal s3 mb s3://shield-claim-images || true
awslocal s3api put-bucket-lifecycle-configuration \
  --bucket shield-claim-images \
  --lifecycle-configuration file:///etc/localstack/lifecycle.json || echo "lifecycle rule skipped"
DLQ_URL=$(awslocal sqs create-queue --queue-name shield-claims-intake-dlq --query QueueUrl --output text)
INTAKE_URL=$(awslocal sqs create-queue --queue-name shield-claims-intake --query QueueUrl --output text)
awslocal sqs create-queue --queue-name shield-claims-estimated
DLQ_ARN=$(awslocal sqs get-queue-attributes --queue-url "$DLQ_URL" --attribute-names QueueArn --query Attributes.QueueArn --output text)
awslocal sqs set-queue-attributes \
  --queue-url "$INTAKE_URL" \
  --attributes "{\"RedrivePolicy\":\"{\\\"deadLetterTargetArn\\\":\\\"$DLQ_ARN\\\",\\\"maxReceiveCount\\\":\\\"3\\\"}\",\"VisibilityTimeout\":\"30\"}"
awslocal sns create-topic --name shield-claim-notifications

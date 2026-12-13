# Account 4 — Photos and queues

You run `claims-intake-service` on port 8081. You also create the shared resources the other accounts call: the container registry, the photo bucket, the three queues, the notification topic, and the access key.

Do this account's AWS setup before the other four start their containers. The [shared EC2 and Docker setup](README.md) still applies to your instance, after the images have been pushed.

Pick one region and tell the group. Every queue, the topic, the database endpoints, and every EC2 instance must use it. The bucket name is global. `shield-claim-images` is the name in the code. If S3 says the name is taken, choose `shield-claim-images-<group>`, edit that name in `deploy/iam-lab-keys.json`, and set `APP_AWS_BUCKET` to the new name in your env file and in account 5's env file.

## 1. ECR repositories

With an admin user of this account:

```bash
aws configure
sh deploy/create-ecr-repos.sh
```

That creates `shield-discovery-server`, `shield-api-gateway`, `shield-policy-service`, `shield-claims-intake-service`, `shield-claims-record-service`, `shield-claims-status-service`, `shield-damage-assessment-service`, and `shield-notification-service`.

`ECR_REGISTRY` is the value shown by:

```bash
aws sts get-caller-identity --query Account --output text
```

joined as `<account-id>.dkr.ecr.<region>.amazonaws.com`. Send that string to every other account.

Push the eight images from GitHub Actions when this account's keys are the pipeline secrets, or from a laptop with several gigabytes of memory. A `t3.micro` cannot compile them. From the repository root on the laptop, after `docker login` to `ECR_REGISTRY`:

```bash
for service in discovery-server api-gateway policy-service claims-intake-service \
  claims-record-service claims-status-service damage-assessment-service notification-service
do
  docker build -t "$ECR_REGISTRY/shield-$service:latest" "$service"
  docker push "$ECR_REGISTRY/shield-$service:latest"
done
```

The `aws` profile, which publishes the public IP, is inside these images. Rebuild and push after that profile exists. Images built before this change still register a private Docker address.

## 2. Access key

IAM, Users, Create user `shield-lab`. Attach an inline policy whose JSON is `deploy/iam-lab-keys.json`. Create an access key.

This key is allowed to pull and push the images, read and write `s3://shield-claim-images/claims/*`, use the three queues, publish to the topic, and call `rekognition:DetectLabels`.

Send the key id and the secret to accounts 1 and 5. Each of those accounts stores the two values in its own Secrets Manager secret `app_aws_credentials`. Send the same key to accounts 2 and 3 as well, but only so they can `docker login`. Their containers do not receive it.

On this account, create the same secret for the intake container:

```json
{"APP_AWS_ACCESS_KEY":"<shield-lab access key id>","APP_AWS_SECRET_KEY":"<shield-lab secret>"}
```

Attach an instance role that can call `secretsmanager:GetSecretValue` on `app_aws_credentials`, and set the metadata hop limit to 2.

## 3. Bucket

S3, Create bucket.

- Name `shield-claim-images` (or the group name you chose).
- Region: the shared region.
- Block all public access: **On**. Photos are read with a 15-minute presigned URL, so the bucket stays private.

Leave versioning off. The default SSE-S3 encryption is enough.

## 4. Queues and topic

Run these in the shared region. The dead-letter queue must exist before the intake queue, because the intake queue points at it.

```bash
aws sqs create-queue --queue-name shield-claims-intake-dlq
aws sqs create-queue --queue-name shield-claims-estimated
DLQ_URL=$(aws sqs get-queue-url --queue-name shield-claims-intake-dlq --query QueueUrl --output text)
DLQ_ARN=$(aws sqs get-queue-attributes --queue-url "$DLQ_URL" --attribute-names QueueArn --query Attributes.QueueArn --output text)
cat > /tmp/intake-queue.json << EOF
{
  "VisibilityTimeout": "30",
  "RedrivePolicy": "{\"deadLetterTargetArn\":\"$DLQ_ARN\",\"maxReceiveCount\":\"3\"}"
}
EOF
aws sqs create-queue --queue-name shield-claims-intake --attributes file:///tmp/intake-queue.json
aws sns create-topic --name shield-claim-notifications
```

Copy the `TopicArn` from the last command. Send it to account 1. It looks like `arn:aws:sns:ap-south-1:111122223333:shield-claim-notifications`.

The intake queue receives the new claim. After three failed reads, SQS moves the message to `shield-claims-intake-dlq`. Assessment publishes to `shield-claims-estimated`. Notification reads that queue.

## 5. Security group `shield-intake` on the EC2 instance

| Type | Port | Source |
|---|---|---|
| SSH | 22 | Anushath’s laptop public IP, as `/32` |
| Custom TCP | 8081 | Account 1, Thasneem, `3.104.193.200/32` |

Only the gateway calls intake. Assessment reads the queue, so it does not need port 8081.

## Environment file

```bash
cp deploy/env/account-4.env.example deploy/env/account-4.env
```

The example file already contains this account's values. `PUBLIC_IP` is `16.176.44.41`. `DISCOVERY_PUBLIC_IP` is `3.104.193.200`. `POLICY_PUBLIC_IP` is `52.63.44.214`. `RECORD_PUBLIC_IP` is `54.253.6.39`. `APP_AWS_CREDENTIALS_SECRET` is `app_aws_credentials`. `AWS_REGION` is `ap-southeast-2`. `APP_AWS_BUCKET` is `shield-claim-images`.

Wait until `DISCOVERY_PUBLIC_IP`, `POLICY_PUBLIC_IP`, and `RECORD_PUBLIC_IP` are real before starting the container.

## Start

```bash
docker compose --env-file deploy/env/account-4.env -f deploy/account-4.yml pull
docker compose --env-file deploy/env/account-4.env -f deploy/account-4.yml up -d
```

## Done when

On account 1's Eureka page, `CLAIMS-INTAKE-SERVICE` is UP at `<your public IP>:8081`.

An upload through the gateway returns `202` with `claimId`, `status` QUEUED, `submittedAt`, and a 15-minute `imageUrl`:

```bash
curl -H "Authorization: Bearer <token>" \
  -F policyNumber=SM-10001 -F photo=@photo.jpg \
  http://<account-1-public-ip>:8080/api/claims
```

`<token>` comes from `POST /api/login`. That login call still needs the CSRF cookie from `GET /api/csrf`. The endpoint guide has both curls.

## Send to the group

| To | Send |
|---|---|
| All accounts | `ECR_REGISTRY`, region, and the `shield-lab` access key |
| Account 1 | the SNS topic ARN |
| Account 5 | the bucket name, and the key again so status and assessment can store it in `app_aws_credentials` |
| Account 1 | your EC2 public IP, so it can open port 8081 |

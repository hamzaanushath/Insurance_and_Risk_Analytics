# Shield Mutual — AI-Driven Auto Claims Processing

Eight Java 21 services for the EEI6369 Cloud Computing mini project. A policyholder photo is accepted immediately, and damage assessment happens from a queue.

| Service | Port | Role |
| --- | --- | --- |
| discovery-server | 8761 | Eureka registry |
| api-gateway | 8080 | Only public HTTP entry |
| claims-intake-service | 8081 | Policy check, S3 put, claim row, SQS send, `202` |
| policy-service | 8082 | Coverage. Database `policydb` |
| claims-record-service | 8083 | Only writer of claim rows. Database `claimsdb` |
| claims-status-service | 8084 | Read API and a 15-minute image link |
| damage-assessment-service | 8085 | Reads the intake queue, two messages at a time |
| notification-service | 8086 | Reads the estimate queue and publishes SNS |

Claim status moves `QUEUED` → `ASSESSING` → `ESTIMATED` → `NOTIFIED`. The same `claimId` is safe to process more than once.

## Run the tests

Java 21 and Maven 3.9 or newer.

```bash
mvn test
```

## Run locally

Docker Compose starts PostgreSQL, LocalStack (S3, SQS, SNS) and all eight services. Rekognition is stubbed, so a local photo is scored as a bumper dent (`MODERATE`, `LKR 75000-200000`).

```bash
docker compose up --build
```

Open `http://localhost:8080` for the desk. Sign in with a user id of `Thasneem`, `Ashan`, `Fazna`, `Anushath`, or `Zazna`, and the password `password`. Login sends the CSRF cookie from `GET /api/csrf`. Later calls send `Authorization: Bearer`. A bearer token is enough for `POST /api/policies` and `POST /api/claims`. Seeded policies: `SM-10001` is active, `SM-10002` is lapsed. A new holder does not send a policy number. The service assigns the next one, such as `SM-10003`.

```bash
CSRF=$(curl -s -c cookies.txt -b cookies.txt http://localhost:8080/api/csrf | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')
curl -b cookies.txt -c cookies.txt -H "X-XSRF-TOKEN: $CSRF" -H 'Content-Type: application/json' \
  -d '{"userId":"Thasneem","password":"password"}' \
  http://localhost:8080/api/login
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/policies
curl -H "Authorization: Bearer <token>" -H 'Content-Type: application/json' \
  -d '{"holderName":"K. Fernando","vehicleRegistration":"WP-CAB-1003","status":"ACTIVE","coverLimit":4000000,"deductible":25000}' \
  http://localhost:8080/api/policies
curl -H "Authorization: Bearer <token>" -F policyNumber=SM-10003 -F photo=@photo.jpg http://localhost:8080/api/claims
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/claims
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/claims/<claimId>
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/notifications
```

The upload returns `202` with a `claimId`, a display `claimNumber` such as `CLM-10001`, `submittedAt`, and a 15-minute `imageUrl`. The desk shows that photo, the claim number, and the submitted time. The UUID stays on the row and is not shown. The claims list is newest submitted time first, then claim id descending. It then reads `GET /api/notifications` about every 3 seconds. A new notice loads only that claim, marks the row gold, and fades the gold after 10 seconds. Refresh reloads the whole claims list. A lapsed policy returns `409` and nothing is stored. The full call list is in [docs/Shield-Mutual-Endpoint-Guide.pdf](docs/Shield-Mutual-Endpoint-Guide.pdf).

On the lab, account 4 builds and pushes the images. Pull `api-gateway` on account 1, `claims-record-service` on account 3, `claims-intake-service` on account 4, and `claims-status-service` on account 5. Policy, notification, assessment, and discovery stay on their current images.

Give Eureka a few seconds after the containers start. `http://localhost:8761` shows the registry. `GET http://localhost:8080/api/gateway/services/claims-intake-service` shows the address the gateway resolved.

## What the queue changes

Intake does three short writes (photo, claim row, queue message) and returns. The assessment container never takes more than two messages at once. A storm becomes queue depth, not a crashed upload. If a message fails three times, SQS moves it to `shield-claims-intake-dlq`. A sweeper republishes rows that are still `QUEUED`.

## Five AWS accounts

The lab runs one EC2 instance in each of five accounts. Setup for each account is in [docs/accounts](docs/accounts/README.md).

| Account | Compose file | Containers |
|---|---|---|
| 1 Front door and notices | `deploy/account-1.yml` | discovery, gateway, notification, RDS `notificationdb` |
| 2 Policy | `deploy/account-2.yml` | policy-service, RDS `policydb` |
| 3 Record | `deploy/account-3.yml` | claims-record-service, RDS `claimsdb` |
| 4 Photos and queues | `deploy/account-4.yml` | claims-intake-service, plus the bucket, queues, topic, and ECR images |
| 5 Assessment and status | `deploy/account-5.yml` | damage-assessment-service, claims-status-service |

Account 4 creates the access key in `deploy/iam-lab-keys.json`. Accounts 1, 4, and 5 store that key in a Secrets Manager secret named `app_aws_credentials`, with JSON keys `APP_AWS_ACCESS_KEY` and `APP_AWS_SECRET_KEY`. Leave `APP_AWS_ENDPOINT` empty so the SDK calls real AWS. The `aws` Spring profile publishes `EUREKA_INSTANCE_IP_ADDRESS`, which must be the instance public IP. Copy `deploy/env/account-N.env.example` to `deploy/env/account-N.env` on that host.

`docker-compose.aws.yml` remains the single-host layout: one EC2, one RDS instance, and the instance role in `deploy/iam-instance-role.json`. The five-account lab does not use that file.

Photos go to `s3://shield-claim-images` under `claims/{year}/{month}/{claimId}.jpg`. The lifecycle rule in `docker/localstack/lifecycle.json` keeps them in Standard for 30 days, Standard-IA until day 90, then Glacier. Apply that same rule to the real bucket.

Pipeline: `.github/workflows/devsecops.yml`. A push to `master` or `main`, a pull request, or **Run workflow** on the Actions tab runs unit tests, SonarQube with the quality gate, a Docker build, Trivy (a CRITICAL finding fails the build), and an ECR push into the account that owns the GitHub AWS keys. Build those images in account 4 for this lab. If the repository variable `EC2_INSTANCE_ID` is set, Systems Manager still updates the single host only.

Repository secrets: `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `SONAR_TOKEN`. Repository variable: `AWS_REGION`.

## Documentation (PDF)

| Document | Contents |
| --- | --- |
| [Shield-Mutual-Architecture-Diagram.pdf](docs/Shield-Mutual-Architecture-Diagram.pdf) | Five accounts, eight services, shared AWS, Eureka, async flow, secrets |
| [Shield-Mutual-API-Request-Flow.pdf](docs/Shield-Mutual-API-Request-Flow.pdf) | API call map and numbered request flow, after sign-in |
| [Shield-Mutual-Endpoint-Guide.pdf](docs/Shield-Mutual-Endpoint-Guide.pdf) | Desk sign-in, bearer token, CSRF on login, notice refresh, internal ports |
| [Shield-Mutual-Five-Account-Setup.pdf](docs/Shield-Mutual-Five-Account-Setup.pdf) | Per-account setup, RDS, security groups |
| [Shield-Mutual-Inbound-Rules.pdf](docs/Shield-Mutual-Inbound-Rules.pdf) | Inbound ports by account, name, and IP |
| [Shield-Mutual-Auto-Claims-Architecture.pdf](docs/Shield-Mutual-Auto-Claims-Architecture.pdf) | Full architecture and DevSecOps proposal |
| [Detailed_Document.pdf](docs/Detailed_Document.pdf) | Combined reference from every doc in `docs/` |

Open the live architecture view in Cursor: `canvases/shield-mutual-architecture.canvas.tsx` (beside the chat).

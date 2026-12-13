# Account 5 — Assessment and status

You run two containers and create no database, bucket, queue, or topic.

| Container | Port | Who may connect |
|---|---|---|
| claims-status-service | 8084 | Account 1's gateway |
| damage-assessment-service | 8085 | Nobody. It polls the intake queue and calls the record service. |

Do the [shared EC2 and Docker setup](README.md) after account 4 has pushed the images and created the bucket and queues. Start the containers after account 1's discovery server and account 3's record service are up.

## Security group `shield-workers` on the EC2 instance

| Type | Port | Source |
|---|---|---|
| SSH | 22 | Zazna’s laptop public IP, as `/32` |
| Custom TCP | 8084 | Account 1, Thasneem, `3.104.193.200/32` |

Do not open 8085. Assessment makes only outbound calls. Outbound traffic stays at the default "all", which covers S3, SQS, Rekognition, Eureka, and the record service.

## Values you collect

From account 4:

- `ECR_REGISTRY` and the region
- the `shield-lab` access key id and secret, stored here as secret `app_aws_credentials`
- the bucket name (`shield-claim-images`, unless the group had to rename it)

From account 1: `DISCOVERY_PUBLIC_IP`.

From account 3: `RECORD_PUBLIC_IP`.

The queues are looked up by name with account 4's key: `shield-claims-intake` and `shield-claims-estimated`. You do not create them.

## Environment file

```bash
cp deploy/env/account-5.env.example deploy/env/account-5.env
```

The example file already contains this account's values. `PUBLIC_IP` is `32.236.159.134`. `DISCOVERY_PUBLIC_IP` is `3.104.193.200`. `RECORD_PUBLIC_IP` is `54.253.6.39`. `APP_AWS_BUCKET` is `shield-claim-images`. `APP_AWS_CREDENTIALS_SECRET` is `app_aws_credentials`. Create that secret in this account with the JSON keys `APP_AWS_ACCESS_KEY` and `APP_AWS_SECRET_KEY`, using account 4's `shield-lab` key. Attach an instance role that can call `secretsmanager:GetSecretValue` on it, and set the metadata hop limit to 2. `APP_REKOGNITION_MODE` is already `aws` in `deploy/account-5.yml`, so label detection runs with that key.

## Start

```bash
docker compose --env-file deploy/env/account-5.env -f deploy/account-5.yml pull
docker compose --env-file deploy/env/account-5.env -f deploy/account-5.yml up -d
```

## Done when

On account 1's Eureka page, both `CLAIMS-STATUS-SERVICE` and `DAMAGE-ASSESSMENT-SERVICE` are UP at your public IP, on ports 8084 and 8085.

After account 4 accepts a claim, the desk on account 1 follows that claim from `QUEUED` to `ASSESSING`, then `ESTIMATED`, then `NOTIFIED`. `GET /api/claims` returns every claim newest submitted time first, then claim id descending. Each body includes `submittedAt`. After assessment it also includes a `costBand` and an `imageUrl` on the real S3 host. That URL is valid for 15 minutes.

## Send to the group

Send your EC2 public IP to account 1, so it can open Eureka port 8761 to you, and to account 3, so it can open port 8083 to you.

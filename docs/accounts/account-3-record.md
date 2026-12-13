# Account 3 — Record

You run `claims-record-service` on port 8083. You create one RDS instance, `claimsdb`, for this service. Account 1 keeps `notificationdb` on its own RDS instance. You do not create a bucket, a queue, or a topic.

Do the [shared EC2 and Docker setup](README.md) after account 4 has pushed the images. The access key is used only for `docker login`.

## RDS

In the same region as the EC2 instance:

1. RDS, Create database, PostgreSQL 16.
2. Template: Free tier, or Dev/Test. Class `db.t3.micro`.
3. Identifier `shield-record`.
4. Master username `shield`. Choose a password and keep it.
5. Initial database name `claimsdb`.
6. Public access: **Yes**. VPC security group: create `shield-record-db`.
7. Leave Multi-AZ off.

On `shield-record-db`, allow PostgreSQL port 5432 only from this account's EC2 security group. The other accounts do not connect to this database.

## Secret `claims_db_credentials`

In Secrets Manager, in the same region as the EC2 instance, create a secret named `claims_db_credentials`. Choose "Other type of secret" and use these key names:

```json
{"username":"shield","password":"<the RDS master password>"}
```

Attach an IAM role to this EC2 instance that allows `secretsmanager:GetSecretValue` on that secret. Set the metadata hop limit to 2 so the container can use the role. Account 4's `shield-lab` key cannot read a secret in this account.

## Security group `shield-record` on the EC2 instance

| Type | Port | Source |
|---|---|---|
| SSH | 22 | Fazna’s laptop public IP, as `/32` |
| Custom TCP | 8083 | Account 1, Thasneem, `3.104.193.200/32` |
| Custom TCP | 8083 | Account 4, Anushath, `16.176.44.41/32` |
| Custom TCP | 8083 | Account 5, Zazna, `32.236.159.134/32` |

Account 1's notification service, account 4's intake, and account 5's assessment and status all call this port. The gateway does not.

## Environment file

```bash
cp deploy/env/account-3.env.example deploy/env/account-3.env
```

- `PUBLIC_IP` is this instance's public IPv4 address.
- `DISCOVERY_PUBLIC_IP` comes from account 1.
The example file already contains this account's values. `PUBLIC_IP` is `54.253.6.39`. `DISCOVERY_PUBLIC_IP` is Thasneem's `3.104.193.200`. `CLAIMS_DB_URL` is `jdbc:postgresql://database-1.cf8866im2vbx.ap-southeast-2.rds.amazonaws.com:5432/claimsdb?sslmode=require`. `CLAIMS_DB_SECRET` is `claims_db_credentials`. `AWS_REGION` is `ap-southeast-2`.

The container uses `claimsdb` only.

## Start

```bash
docker compose --env-file deploy/env/account-3.env -f deploy/account-3.yml pull
docker compose --env-file deploy/env/account-3.env -f deploy/account-3.yml up -d
```

## Done when

On account 1's Eureka page, `CLAIMS-RECORD-SERVICE` is UP at `<your public IP>:8083`. `GET /api/records` with no status filter returns every claim, newest `submittedAt` first, then claim id descending.

## Send to the group

Send your EC2 public IP to accounts 1, 4, and 5. They set `RECORD_PUBLIC_IP`.

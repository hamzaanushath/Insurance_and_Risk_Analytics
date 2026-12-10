# Account 3 — Record

You run `claims-record-service` on port 8083. You create one RDS instance with two databases: `claimsdb` for this service, and `notificationdb` for the notification container in account 1. You do not create a bucket, a queue, or a topic.

Do the [shared EC2 and Docker setup](README.md) after account 4 has pushed the images. The access key is used only for `docker login`.

## RDS

In the same region as the EC2 instance:

1. RDS, Create database, PostgreSQL 16.
2. Template: Free tier, or Dev/Test. Class `db.t3.micro`.
3. Identifier `shield-record`.
4. Master username `shield`. Choose a password and keep it.
5. Initial database name `claimsdb`.
6. Public access: **Yes**. The notification service in account 1 connects over this public endpoint.
7. VPC security group: create `shield-record-db`.
8. Leave Multi-AZ off.

On `shield-record-db`, inbound rules:

| Type | Port | Source |
|---|---|---|
| PostgreSQL | 5432 | The security group of this account's EC2 instance |
| PostgreSQL | 5432 | Public IP of account 1, as `x.x.x.x/32` |

Create the second database from this EC2 instance:

```bash
docker run --rm -e PGPASSWORD='the-master-password' postgres:16-alpine \
  psql -h <rds-endpoint> -U shield -d claimsdb -c 'CREATE DATABASE notificationdb;'
```

## Security group `shield-record` on the EC2 instance

| Type | Port | Source |
|---|---|---|
| SSH | 22 | Your own IP |
| Custom TCP | 8083 | Public IP of account 1, as `x.x.x.x/32` |
| Custom TCP | 8083 | Public IP of account 4, as `x.x.x.x/32` |
| Custom TCP | 8083 | Public IP of account 5, as `x.x.x.x/32` |

Account 1's notification service, account 4's intake, and account 5's assessment and status all call this port. The gateway does not.

## Environment file

```bash
cp deploy/env/account-3.env.example deploy/env/account-3.env
```

- `PUBLIC_IP` is this instance's public IPv4 address.
- `DISCOVERY_PUBLIC_IP` comes from account 1.
- `CLAIMS_DB_URL` is `jdbc:postgresql://<rds-endpoint>:5432/claimsdb?sslmode=require`.
- `DB_USERNAME` is `shield`. `DB_PASSWORD` is the master password.

The container uses `claimsdb` only. Account 1 uses the same host, username, and password with database name `notificationdb`.

## Start

```bash
docker compose --env-file deploy/env/account-3.env -f deploy/account-3.yml pull
docker compose --env-file deploy/env/account-3.env -f deploy/account-3.yml up -d
```

## Done when

On account 1's Eureka page, `CLAIMS-RECORD-SERVICE` is UP at `<your public IP>:8083`.

## Send to the group

Send your EC2 public IP to accounts 1, 4, and 5. They set `RECORD_PUBLIC_IP`.

Send account 1 all of the following:

- the RDS endpoint
- username `shield` and the master password
- the JDBC URL `jdbc:postgresql://<rds-endpoint>:5432/notificationdb?sslmode=require`

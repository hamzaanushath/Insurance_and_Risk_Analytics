# Account 1 — Front door and notices

You run three containers. You create one RDS instance, `notificationdb`. Notification stores notices there. The gateway stores the five desk users in the same database, table `users`. You do not create a second database, a bucket, a queue, or a topic.

| Container | Port | Who may connect |
|---|---|---|
| discovery-server | 8761 | Accounts 2, 3, 4, and 5 |
| api-gateway | 8080 | The internet. This is the only URL a marker uses. |
| notification-service | 8086 | No inbound rule. It calls out to the record service, the estimated queue, and the topic. |

Do the [shared EC2 and Docker setup](README.md) first. Start discovery as soon as the images exist. Create `notificationdb` and the secret before you start the gateway. Leave notification stopped until account 3 has sent its EC2 address and account 4 has sent the access key and the topic ARN.

## Security group `shield-front`

Create this group and attach it to the instance.

| Type | Port | Source |
|---|---|---|
| SSH | 22 | Thasneem’s laptop public IP, as `/32` |
| Custom TCP | 8080 | `0.0.0.0/0` |
| Custom TCP | 8761 | Account 2, Ashan, `52.63.44.214/32` |
| Custom TCP | 8761 | Account 3, Fazna, `54.253.6.39/32` |
| Custom TCP | 8761 | Account 4, Anushath, `16.176.44.41/32` |
| Custom TCP | 8761 | Account 5, Zazna, `32.236.159.134/32` |

The four `8761` sources are the other accounts’ EC2 addresses. Outbound traffic stays at the default "all".

## RDS `shield-notify`

Create the database in `ap-southeast-2`, in the same VPC as the EC2 instance. Leave Multi-AZ off. Storage can stay at 20 GiB.

1. RDS, Create database, PostgreSQL 16. Template: Free tier, or Dev/Test if Free tier is not offered. Class `db.t3.micro`.
2. Identifier `shield-notify`. Master username `shield`. Choose a password and keep it.
3. Initial database name `notificationdb`.
4. Public access: Yes. VPC security group: create `shield-notify-db`.

On `shield-notify-db`, allow PostgreSQL port 5432 only from this account's EC2 security group `shield-front`. The other accounts do not connect to this database.

## Secret `notification_db_credentials`

In Secrets Manager, in `ap-southeast-2`, create a secret named `notification_db_credentials`. Choose "Other type of secret" and use these key names:

```json
{"username":"shield","password":"<the RDS master password>"}
```

Attach an IAM role to this EC2 instance that allows `secretsmanager:GetSecretValue` on that secret and on `app_aws_credentials`. Set the metadata hop limit to 2 so the container can use the role.

## Secret `app_aws_credentials`

In the same region, create a second secret named `app_aws_credentials`. The values are account 4's `shield-lab` key. Use these key names:

```json
{"APP_AWS_ACCESS_KEY":"<shield-lab access key id>","APP_AWS_SECRET_KEY":"<shield-lab secret>"}
```

The instance role reads this secret. The key is not written in the env file. Account 4's key cannot call Secrets Manager in this account.

## Values you collect

From account 4:

- `ECR_REGISTRY`
- region
- access key id and secret
- SNS topic ARN (`arn:aws:sns:...:shield-claim-notifications`)
- the estimated queue is named `shield-claims-estimated` in that same account

From your own EC2 console: the instance public IPv4 address. This is `PUBLIC_IP`.

## Environment file

```bash
cp deploy/env/account-1.env.example deploy/env/account-1.env
```

The example file already contains this account's values. `PUBLIC_IP` is `3.104.193.200`. `RECORD_PUBLIC_IP` is Fazna's `54.253.6.39`. `NOTIFICATION_DB_URL` is:

```text
jdbc:postgresql://database-1.c3kk8symys12.ap-southeast-2.rds.amazonaws.com:5432/notificationdb?sslmode=require
```

`NOTIFICATION_DB_SECRET` is `notification_db_credentials`. `APP_AWS_CREDENTIALS_SECRET` is `app_aws_credentials`. `AWS_REGION` is `ap-southeast-2`. `SNS_TOPIC_ARN` is `arn:aws:sns:ap-southeast-2:008485360063:shield-claim-notifications`.

## Start

Discovery can start before the database URL is known. The gateway and notification both need `NOTIFICATION_DB_URL` and the secret `notification_db_credentials`. The gateway creates the `users` table and will not sign anyone in until that database answers. Fill the URL and the secret in before starting the gateway. Leave notification stopped until account 3 has sent its address and account 4 has sent the key and the topic ARN.

```bash
docker compose --env-file deploy/env/account-1.env -f deploy/account-1.yml pull
docker compose --env-file deploy/env/account-1.env -f deploy/account-1.yml up -d discovery-server api-gateway
```

Open `http://<PUBLIC_IP>:8761`. The registry page should load. Send `PUBLIC_IP` to accounts 2, 3, 4, and 5. They use it as `DISCOVERY_PUBLIC_IP`.

After accounts 3 and 4 are up:

```bash
docker compose --env-file deploy/env/account-1.env -f deploy/account-1.yml up -d
```

## Done when

- `http://<PUBLIC_IP>:8761` lists `POLICY-SERVICE`, `CLAIMS-RECORD-SERVICE`, `CLAIMS-INTAKE-SERVICE`, `CLAIMS-STATUS-SERVICE`, and `DAMAGE-ASSESSMENT-SERVICE`, each with a public IP.
- The desk at `http://3.104.193.200:8080` accepts Thasneem, Ashan, Fazna, Anushath, or Zazna, with password `password`.
- After sign-in, `GET /api/policies` with `Authorization: Bearer` lists the holders once account 2 is up.
- `GET /api/policies/SM-10001` returns the seeded holder.
- `GET /api/claims` lists every claim, newest submitted time first, then claim id descending. Each row shows the claim number, such as `CLM-10001`, and the submitted time. The UUID stays off the page.
- A photo upload to `POST /api/claims`, with the bearer token, returns `202` with the claim id, `submittedAt`, and a 15-minute `imageUrl`. The desk shows that photo at once, then reads `GET /api/notifications` and shows that claim as `NOTIFIED`.

## Send to the group

Send your EC2 public IP. The other four accounts put it in `DISCOVERY_PUBLIC_IP`.

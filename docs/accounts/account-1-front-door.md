# Account 1 — Front door and notices

You run three containers and create no AWS data resources.

| Container | Port | Who may connect |
|---|---|---|
| discovery-server | 8761 | Accounts 2, 3, 4, and 5 |
| api-gateway | 8080 | The internet. This is the only URL a marker uses. |
| notification-service | 8086 | No inbound rule. It calls out to the record service, the estimated queue, and the topic. |

Do the [shared EC2 and Docker setup](README.md) first. Start discovery and the gateway as soon as the images exist. Leave notification stopped until account 3 and account 4 have sent you their values.

## Security group `shield-front`

Create this group and attach it to the instance.

| Type | Port | Source |
|---|---|---|
| SSH | 22 | Your own IP |
| Custom TCP | 8080 | `0.0.0.0/0` |
| Custom TCP | 8761 | Public IP of account 2, as `x.x.x.x/32` |
| Custom TCP | 8761 | Public IP of account 3, as `x.x.x.x/32` |
| Custom TCP | 8761 | Public IP of account 4, as `x.x.x.x/32` |
| Custom TCP | 8761 | Public IP of account 5, as `x.x.x.x/32` |

Add each `8761` rule when that account tells you its public IP. Outbound traffic stays at the default "all".

## Values you collect

From account 3:

- RDS endpoint
- database username and password
- confirmation that database `notificationdb` exists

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

Set `NOTIFICATION_DB_URL` to:

```text
jdbc:postgresql://<account-3-rds-endpoint>:5432/notificationdb?sslmode=require
```

Set `RECORD_PUBLIC_IP` to account 3's EC2 public IP. Set `APP_AWS_ACCESS_KEY`, `APP_AWS_SECRET_KEY`, and `SNS_TOPIC_ARN` from account 4.

## Start

Discovery and the gateway can start before the database URL is known. Notification fails its database connection until `NOTIFICATION_DB_URL` is real, so fill that in before the last command.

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
- `curl http://<PUBLIC_IP>:8080/api/policies/SM-10001` returns the seeded holder after account 2 is up.
- A photo upload to `http://<PUBLIC_IP>:8080/api/claims` returns `202`, and the later poll reaches `NOTIFIED`.

## Send to the group

Send your EC2 public IP. The other four accounts put it in `DISCOVERY_PUBLIC_IP`. Account 3 also puts it on the RDS security group so notification can open `notificationdb`.

# Account 2 — Policy

You run `policy-service` on port 8082 and you create the only database it uses, `policydb`. You do not create a bucket, a queue, or a topic.

Do the [shared EC2 and Docker setup](README.md) after account 4 has pushed the images and given you the registry address and the access key. The access key is used only for `docker login`. It is not placed in the policy container. The database username and password are read from Secrets Manager when the `aws` profile starts.

## RDS

In the same region as the EC2 instance:

1. RDS, Create database, PostgreSQL 16.
2. Template: Free tier, or Dev/Test if Free tier is not offered. Class `db.t3.micro`.
3. Identifier `shield-policy`.
4. Master username `shield`. Choose a password and keep it.
5. Initial database name `policydb`.
6. Public access: **Yes**.
7. VPC security group: create `shield-policy-db`.
8. Storage can stay at the default 20 GiB. Leave Multi-AZ off.

On `shield-policy-db`, inbound rule:

| Type | Port | Source |
|---|---|---|
| PostgreSQL | 5432 | The security group of this account's EC2 instance |

The database does not accept connections from the other accounts.

## Secret `policy_db_credentials`

In Secrets Manager, in the same region as the EC2 instance, create a secret named `policy_db_credentials`. Choose "Other type of secret" and use these key names:

```json
{"username":"shield","password":"<the RDS master password>"}
```

Attach an IAM role to this EC2 instance that allows `secretsmanager:GetSecretValue` on that secret. On the instance, set the metadata hop limit to 2 so the container can use the role. Account 4's `shield-lab` key cannot read a secret in this account.

## Security group `shield-policy` on the EC2 instance

| Type | Port | Source |
|---|---|---|
| SSH | 22 | Ashan’s laptop public IP, as `/32` |
| Custom TCP | 8082 | Account 1, Thasneem, `3.104.193.200/32` |
| Custom TCP | 8082 | Account 4, Anushath, `16.176.44.41/32` |

Account 1's gateway reads a policy. Account 4's intake checks the policy before it stores a photo. No other account needs this port.

## Environment file

```bash
cp deploy/env/account-2.env.example deploy/env/account-2.env
```

- `PUBLIC_IP` is this instance's public IPv4 address.
- `DISCOVERY_PUBLIC_IP` comes from account 1.
The example file already contains this account's values. `PUBLIC_IP` is `52.63.44.214`. `DISCOVERY_PUBLIC_IP` is Thasneem's `3.104.193.200`. `POLICY_DB_URL` is `jdbc:postgresql://database-1.cpg6ccgk8w88.ap-southeast-2.rds.amazonaws.com:5432/policydb?sslmode=require`. `POLICY_DB_SECRET` is `policy_db_credentials`. `AWS_REGION` is `ap-southeast-2`. `ECR_REGISTRY` is `008485360063.dkr.ecr.ap-southeast-2.amazonaws.com`.

## Start

```bash
docker compose --env-file deploy/env/account-2.env -f deploy/account-2.yml pull
docker compose --env-file deploy/env/account-2.env -f deploy/account-2.yml up -d
```

The service creates the `policies` table and seeds `SM-10001` (active) and `SM-10002` (lapsed) when the table is empty. A later holder does not send a policy number. The service assigns the next one, such as `SM-10003`.

## Done when

On account 1's Eureka page, `POLICY-SERVICE` is UP at `<your public IP>:8082`.

From account 1:

```bash
curl -H "Authorization: Bearer <token>" http://<account-1-public-ip>:8080/api/policies/SM-10001
```

The token comes from `POST /api/login` on port 8080. The body has `"status":"ACTIVE"`.

## Send to the group

Send your EC2 public IP to account 1 (for the security group on port 8082, and so account 1 can tell account 4) and to account 4. Account 4 sets `POLICY_PUBLIC_IP`.

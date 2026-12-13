# Five AWS accounts

The printable guide is [Shield-Mutual-Five-Account-Setup.pdf](../Shield-Mutual-Five-Account-Setup.pdf).

The university lab runs the eight containers on five EC2 instances, one instance in each AWS account. Every account uses the **same region**. Agree the region before anyone creates a resource. The examples below use `ap-south-1`. Replace it everywhere if the group chooses another region.

Images are stored once, in account 4. The other four accounts pull those images with account 4's access key. Account 4 also owns the bucket, the queues, and the notification topic. Accounts 1 and 5 call those with the same key. The databases stay next to the service that writes them.

| Account | Containers | Creates in AWS | Guide |
|---|---|---|---|
| 1 Front door and notices | discovery-server, api-gateway, notification-service | RDS database `notificationdb`. Uses account 4's queue and topic. | [account-1](account-1-front-door.md) |
| 2 Policy | policy-service | RDS database `policydb` | [account-2](account-2-policy.md) |
| 3 Record | claims-record-service | RDS database `claimsdb` | [account-3](account-3-record.md) |
| 4 Photos and queues | claims-intake-service | ECR images, S3 bucket, three SQS queues, SNS topic, the shared access key | [account-4](account-4-photos.md) |
| 5 Assessment and status | damage-assessment-service, claims-status-service | Nothing. Uses account 4's bucket, queues, and Rekognition. | [account-5](account-5-assessment.md) |

## Order

1. Account 4 creates the bucket, queues, topic, ECR repositories, and the access key, then pushes the eight images.
2. Account 1 starts discovery and the gateway, and sends its public IP to the other four accounts.
3. Account 1 creates RDS `notificationdb`. Accounts 2 and 3 create their RDS instances and start their services.
4. Account 4 starts intake after it has the policy and record addresses.
5. Account 5 starts assessment and status after it has the record address and the access key.
6. Account 1 starts notification last.

Open the desk on account 1, port 8080, and sign in. `POST /api/claims` returns `202` with the claim id, `submittedAt`, and a 15-minute `imageUrl`. The desk shows that photo, the claim number such as `CLM-10001`, and the submitted time at once. The UUID stays off the page. `GET /api/policies` lists every holder. `GET /api/claims` lists every claim, newest submitted time first, then claim id descending. A new row from `GET /api/notifications` reloads that claim until `status` is `NOTIFIED`. Those calls send `Authorization: Bearer`. The five users live in `notificationdb`.

Account 4 builds and pushes the images. Pull `api-gateway` on account 1, `policy-service` on account 2, `claims-record-service` on account 3, `claims-intake-service` on account 4, and `claims-status-service` on account 5. A new holder receives the next policy number, such as `SM-10003`. Leave notification, assessment, and discovery on their current images. No new database, secret, or security group.

## Every EC2 host

Use Amazon Linux 2023, instance type `t3.micro`, and a public IPv4 address. After SSH:

```bash
sudo dnf install -y docker git
sudo systemctl enable --now docker
sudo usermod -aG docker ec2-user
```

Log out and back in so the `docker` group applies. Clone this repository onto the instance.

On every host, configure the AWS CLI with the access key created in account 4, then log Docker in to that account's registry:

```bash
aws configure
aws ecr get-login-password --region ap-south-1 \
  | docker login --username AWS --password-stdin 123456789012.dkr.ecr.ap-south-1.amazonaws.com
```

`ECR_REGISTRY` is `<account-4-id>.dkr.ecr.<region>.amazonaws.com`. A `t3.micro` does not have enough memory to build the images. Pull them.

Copy the matching `deploy/env/account-N.env.example` to `deploy/env/account-N.env`, fill it in, and start:

```bash
docker compose --env-file deploy/env/account-1.env -f deploy/account-1.yml pull
docker compose --env-file deploy/env/account-1.env -f deploy/account-1.yml up -d
```

`PUBLIC_IP` in that file must be this instance's public IPv4 address. With the `aws` profile, Eureka publishes that address. If Eureka shows `172.x` instead, the other accounts cannot call this service.

The single-host file `docker-compose.aws.yml` is the one-account alternative. This lab does not use it.

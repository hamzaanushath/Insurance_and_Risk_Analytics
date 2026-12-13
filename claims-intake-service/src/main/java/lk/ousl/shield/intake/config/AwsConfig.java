package lk.ousl.shield.intake.config;

import java.net.URI;
import java.time.Duration;
import lk.ousl.shield.intake.client.ClaimQueue;
import lk.ousl.shield.intake.client.ObjectStorage;
import lk.ousl.shield.intake.client.PhotoLink;
import lk.ousl.shield.intake.dto.ClaimMessage;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.SqsClientBuilder;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

@Configuration
@EnableConfigurationProperties(AwsSettings.class)
public class AwsConfig {

    @Bean
    S3Client s3Client(AwsSettings aws) {
        S3ClientBuilder builder = S3Client.builder().region(Region.of(aws.region()));
        if (present(aws.endpoint())) {
            builder.endpointOverride(URI.create(aws.endpoint())).forcePathStyle(true);
        }
        applyCredentials(builder, aws);
        return builder.build();
    }

    @Bean
    SqsClient sqsClient(AwsSettings aws) {
        SqsClientBuilder builder = SqsClient.builder().region(Region.of(aws.region()));
        if (present(aws.endpoint())) {
            builder.endpointOverride(URI.create(aws.endpoint()));
        }
        applyCredentials(builder, aws);
        return builder.build();
    }

    @Bean
    S3Presigner s3Presigner(AwsSettings aws) {
        var builder = S3Presigner.builder().region(Region.of(aws.region()));
        String endpoint = firstPresent(aws.publicEndpoint(), aws.endpoint());
        if (endpoint != null) {
            builder.endpointOverride(URI.create(endpoint))
                    .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build());
        }
        if (present(aws.accessKey()) && present(aws.secretKey())) {
            builder.credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(aws.accessKey(), aws.secretKey())));
        }
        return builder.build();
    }

    @Bean
    PhotoLink photoLink(S3Presigner presigner, AwsSettings aws) {
        return key -> presigner.presignGetObject(GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(15))
                .getObjectRequest(GetObjectRequest.builder().bucket(aws.bucket()).key(key).build())
                .build()).url().toString();
    }

    @Bean
    ObjectStorage objectStorage(S3Client s3, AwsSettings aws) {
        return (key, bytes, contentType) -> s3.putObject(
                PutObjectRequest.builder().bucket(aws.bucket()).key(key).contentType(contentType).build(),
                RequestBody.fromBytes(bytes));
    }

    @Bean
    ClaimQueue claimQueue(SqsClient sqs, AwsSettings aws) {
        return new ClaimQueue() {
            private volatile String queueUrl;

            @Override
            public void send(ClaimMessage message) {
                if (queueUrl == null) {
                    queueUrl = sqs.getQueueUrl(GetQueueUrlRequest.builder().queueName(aws.intakeQueue()).build()).queueUrl();
                }
                sqs.sendMessage(SendMessageRequest.builder().queueUrl(queueUrl).messageBody(message.toJson()).build());
            }
        };
    }

    private static void applyCredentials(S3ClientBuilder builder, AwsSettings aws) {
        if (present(aws.accessKey()) && present(aws.secretKey())) {
            builder.credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(aws.accessKey(), aws.secretKey())));
        }
    }

    private static void applyCredentials(SqsClientBuilder builder, AwsSettings aws) {
        if (present(aws.accessKey()) && present(aws.secretKey())) {
            builder.credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(aws.accessKey(), aws.secretKey())));
        }
    }

    private static String firstPresent(String preferred, String fallback) {
        if (present(preferred)) {
            return preferred;
        }
        if (present(fallback)) {
            return fallback;
        }
        return null;
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }
}

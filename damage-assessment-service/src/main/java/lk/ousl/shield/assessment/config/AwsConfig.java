package lk.ousl.shield.assessment.config;

import java.net.URI;
import java.util.List;
import lk.ousl.shield.assessment.client.DamageVision;
import lk.ousl.shield.assessment.client.EstimatePublisher;
import lk.ousl.shield.assessment.client.ImageStore;
import lk.ousl.shield.assessment.dto.ClaimMessage;
import lk.ousl.shield.assessment.service.DamageRules;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.rekognition.RekognitionClient;
import software.amazon.awssdk.services.rekognition.model.DetectLabelsRequest;
import software.amazon.awssdk.services.rekognition.model.Image;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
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
        if (hasKeys(aws)) {
            builder.credentialsProvider(credentials(aws));
        }
        return builder.build();
    }

    @Bean
    SqsClient sqsClient(AwsSettings aws) {
        SqsClientBuilder builder = SqsClient.builder().region(Region.of(aws.region()));
        if (present(aws.endpoint())) {
            builder.endpointOverride(URI.create(aws.endpoint()));
        }
        if (hasKeys(aws)) {
            builder.credentialsProvider(credentials(aws));
        }
        return builder.build();
    }

    @Bean
    @ConditionalOnProperty(name = "app.rekognition.mode", havingValue = "aws")
    RekognitionClient rekognitionClient(AwsSettings aws) {
        var builder = RekognitionClient.builder().region(Region.of(aws.region()));
        if (present(aws.endpoint())) {
            builder.endpointOverride(URI.create(aws.endpoint()));
        }
        if (hasKeys(aws)) {
            builder.credentialsProvider(credentials(aws));
        }
        return builder.build();
    }

    @Bean
    ImageStore imageStore(S3Client s3, AwsSettings aws) {
        return key -> s3.getObjectAsBytes(GetObjectRequest.builder().bucket(aws.bucket()).key(key).build()).asByteArray();
    }

    @Bean
    EstimatePublisher estimatePublisher(SqsClient sqs, AwsSettings aws) {
        return new EstimatePublisher() {
            private volatile String queueUrl;

            @Override
            public void publish(ClaimMessage message) {
                if (queueUrl == null) {
                    queueUrl = sqs.getQueueUrl(GetQueueUrlRequest.builder().queueName(aws.estimatedQueue()).build()).queueUrl();
                }
                sqs.sendMessage(SendMessageRequest.builder().queueUrl(queueUrl).messageBody(message.toJson()).build());
            }
        };
    }

    @Bean
    @ConditionalOnProperty(name = "app.rekognition.mode", havingValue = "stub", matchIfMissing = true)
    DamageVision stubVision(DamageRules rules) {
        return image -> rules.fromLabels(List.of("Bumper", "Dent"));
    }

    @Bean
    @ConditionalOnProperty(name = "app.rekognition.mode", havingValue = "aws")
    DamageVision rekognitionVision(RekognitionClient rekognition, DamageRules rules) {
        return image -> {
            var response = rekognition.detectLabels(DetectLabelsRequest.builder()
                    .image(Image.builder().bytes(SdkBytes.fromByteArray(image)).build())
                    .maxLabels(10)
                    .minConfidence(70F)
                    .build());
            var labels = response.labels().stream().map(label -> label.name()).toList();
            return rules.fromLabels(labels);
        };
    }

    private static StaticCredentialsProvider credentials(AwsSettings aws) {
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(aws.accessKey(), aws.secretKey()));
    }

    private static boolean hasKeys(AwsSettings aws) {
        return present(aws.accessKey()) && present(aws.secretKey());
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }
}

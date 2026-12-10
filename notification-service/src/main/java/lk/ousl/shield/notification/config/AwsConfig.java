package lk.ousl.shield.notification.config;

import java.net.URI;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.SnsClientBuilder;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.SqsClientBuilder;

@Configuration
@EnableConfigurationProperties(AwsSettings.class)
public class AwsConfig {

    @Bean
    SqsClient sqsClient(AwsSettings aws) {
        SqsClientBuilder builder = SqsClient.builder().region(Region.of(aws.region()));
        apply(builder, aws);
        return builder.build();
    }

    @Bean
    SnsClient snsClient(AwsSettings aws) {
        SnsClientBuilder builder = SnsClient.builder().region(Region.of(aws.region()));
        apply(builder, aws);
        return builder.build();
    }

    private static void apply(SqsClientBuilder builder, AwsSettings aws) {
        if (aws.endpoint() != null && !aws.endpoint().isBlank()) {
            builder.endpointOverride(URI.create(aws.endpoint()));
        }
        applyCredentials(builder, aws);
    }

    private static void apply(SnsClientBuilder builder, AwsSettings aws) {
        if (aws.endpoint() != null && !aws.endpoint().isBlank()) {
            builder.endpointOverride(URI.create(aws.endpoint()));
        }
        applyCredentials(builder, aws);
    }

    private static void applyCredentials(SqsClientBuilder builder, AwsSettings aws) {
        if (present(aws.accessKey()) && present(aws.secretKey())) {
            builder.credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(aws.accessKey(), aws.secretKey())));
        }
    }

    private static void applyCredentials(SnsClientBuilder builder, AwsSettings aws) {
        if (present(aws.accessKey()) && present(aws.secretKey())) {
            builder.credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(aws.accessKey(), aws.secretKey())));
        }
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }
}

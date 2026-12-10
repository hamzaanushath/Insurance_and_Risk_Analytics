package lk.ousl.shield.status.config;

import java.net.URI;
import java.time.Duration;
import lk.ousl.shield.status.client.ImageLink;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

@Configuration
@EnableConfigurationProperties(AwsSettings.class)
public class AwsConfig {

    @Bean
    S3Presigner s3Presigner(AwsSettings aws) {
        var builder = S3Presigner.builder().region(Region.of(aws.region()));
        String endpoint = firstPresent(aws.publicEndpoint(), aws.endpoint());
        if (endpoint != null) {
            builder.endpointOverride(URI.create(endpoint))
                    .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build());
        }
        if (aws.accessKey() != null && !aws.accessKey().isBlank()
                && aws.secretKey() != null && !aws.secretKey().isBlank()) {
            builder.credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(aws.accessKey(), aws.secretKey())));
        }
        return builder.build();
    }

    private static String firstPresent(String preferred, String fallback) {
        if (preferred != null && !preferred.isBlank()) {
            return preferred;
        }
        if (fallback != null && !fallback.isBlank()) {
            return fallback;
        }
        return null;
    }

    @Bean
    ImageLink imageLink(S3Presigner presigner, AwsSettings aws) {
        return key -> presigner.presignGetObject(GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(15))
                .getObjectRequest(GetObjectRequest.builder().bucket(aws.bucket()).key(key).build())
                .build()).url().toString();
    }
}

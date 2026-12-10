package lk.ousl.shield.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.aws")
public record AwsSettings(
        String region,
        String endpoint,
        String accessKey,
        String secretKey,
        String estimatedQueue,
        String topicArn,
        String topicName) {
}

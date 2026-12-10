package lk.ousl.shield.notification.client;

import lk.ousl.shield.notification.config.AwsSettings;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.CreateTopicRequest;
import software.amazon.awssdk.services.sns.model.PublishRequest;

@Component
public class SnsNoticePublisher implements NoticePublisher {

    private final SnsClient sns;
    private final AwsSettings aws;
    private volatile String topicArn;

    public SnsNoticePublisher(SnsClient sns, AwsSettings aws) {
        this.sns = sns;
        this.aws = aws;
    }

    @Override
    public void publish(String message) {
        sns.publish(PublishRequest.builder().topicArn(topicArn()).message(message).build());
    }

    private String topicArn() {
        if (topicArn != null) {
            return topicArn;
        }
        if (aws.topicArn() != null && !aws.topicArn().isBlank()) {
            topicArn = aws.topicArn();
            return topicArn;
        }
        topicArn = sns.createTopic(CreateTopicRequest.builder().name(aws.topicName()).build()).topicArn();
        return topicArn;
    }
}

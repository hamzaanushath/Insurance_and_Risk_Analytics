package lk.ousl.shield.notification.service;

import lk.ousl.shield.notification.config.AwsSettings;
import lk.ousl.shield.notification.dto.ClaimMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;

@Component
public class EstimatePoller {

    private static final Logger log = LoggerFactory.getLogger(EstimatePoller.class);

    private final SqsClient sqs;
    private final AwsSettings aws;
    private final NotificationService notifications;
    private volatile String queueUrl;

    public EstimatePoller(SqsClient sqs, AwsSettings aws, NotificationService notifications) {
        this.sqs = sqs;
        this.aws = aws;
        this.notifications = notifications;
    }

    @Scheduled(fixedDelay = 2000)
    public void poll() {
        try {
            var messages = sqs.receiveMessage(ReceiveMessageRequest.builder()
                    .queueUrl(queueUrl())
                    .maxNumberOfMessages(2)
                    .waitTimeSeconds(1)
                    .build()).messages();
            for (var message : messages) {
                notifications.notify(ClaimMessage.parse(message.body()));
                sqs.deleteMessage(DeleteMessageRequest.builder()
                        .queueUrl(queueUrl())
                        .receiptHandle(message.receiptHandle())
                        .build());
            }
        } catch (RuntimeException ex) {
            log.warn("Estimate queue poll skipped: {}", ex.getMessage());
        }
    }

    private String queueUrl() {
        if (queueUrl == null) {
            queueUrl = sqs.getQueueUrl(GetQueueUrlRequest.builder().queueName(aws.estimatedQueue()).build()).queueUrl();
        }
        return queueUrl;
    }
}

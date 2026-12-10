package lk.ousl.shield.assessment.service;

import lk.ousl.shield.assessment.config.AwsSettings;
import lk.ousl.shield.assessment.dto.ClaimMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;

@Component
public class IntakePoller {

    private static final Logger log = LoggerFactory.getLogger(IntakePoller.class);
    private static final int WORKER_CAP = 2;

    private final SqsClient sqs;
    private final AwsSettings aws;
    private final AssessmentService assessment;
    private volatile String queueUrl;

    public IntakePoller(SqsClient sqs, AwsSettings aws, AssessmentService assessment) {
        this.sqs = sqs;
        this.aws = aws;
        this.assessment = assessment;
    }

    @Scheduled(fixedDelay = 2000)
    public void poll() {
        try {
            var messages = sqs.receiveMessage(ReceiveMessageRequest.builder()
                    .queueUrl(queueUrl())
                    .maxNumberOfMessages(WORKER_CAP)
                    .waitTimeSeconds(1)
                    .visibilityTimeout(30)
                    .build()).messages();
            for (var message : messages) {
                assessment.assess(ClaimMessage.parse(message.body()));
                sqs.deleteMessage(DeleteMessageRequest.builder()
                        .queueUrl(queueUrl())
                        .receiptHandle(message.receiptHandle())
                        .build());
            }
        } catch (RuntimeException ex) {
            log.warn("Intake queue poll skipped: {}", ex.getMessage());
        }
    }

    private String queueUrl() {
        if (queueUrl == null) {
            queueUrl = sqs.getQueueUrl(GetQueueUrlRequest.builder().queueName(aws.intakeQueue()).build()).queueUrl();
        }
        return queueUrl;
    }
}

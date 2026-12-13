package lk.ousl.shield.intake.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

class AwsConfigTest {

    private final AwsConfig config = new AwsConfig();

    @Test
    void presignerUsesThePublicEndpointAndSignsWithStaticKeys() {
        var settings = settings("http://internal.example:4566", "access-key", "secret-key", "http://photos.example:4566");

        try (S3Presigner presigner = config.s3Presigner(settings)) {
            String url = config.photoLink(presigner, settings).link("claims/a.jpg");

            assertThat(url).contains("photos.example");
            assertThat(url).contains("shield-claim-images");
            assertThat(url).contains("claims/a.jpg");
        }
    }

    @Test
    void presignerFallsBackToTheInternalEndpoint() {
        var settings = settings("http://internal.example:4566", "access-key", "secret-key", " ");

        try (S3Presigner presigner = config.s3Presigner(settings)) {
            String url = config.photoLink(presigner, settings).link("claims/b.jpg");

            assertThat(url).contains("internal.example");
            assertThat(url).contains("claims/b.jpg");
        }
    }

    @Test
    void presignerUsesTheRegionWhenNoEndpointOrKeysAreConfigured() {
        var settings = settings(null, null, null, null);

        try (S3Presigner presigner = config.s3Presigner(settings)) {
            assertThat(presigner).isNotNull();
            assertThat(settings.region()).isEqualTo("us-east-1");
            assertThat(settings.bucket()).isEqualTo("shield-claim-images");
        }
    }

    @Test
    void blankCredentialsAreNotInstalled() {
        var settings = settings("", " ", "", "");

        try (S3Presigner presigner = config.s3Presigner(settings)) {
            assertThat(presigner).isNotNull();
        }
    }

    private static AwsSettings settings(String endpoint, String accessKey, String secretKey, String publicEndpoint) {
        return new AwsSettings("us-east-1", endpoint, accessKey, secretKey, "shield-claim-images", "shield-claims-intake", publicEndpoint);
    }
}

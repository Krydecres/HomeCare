package vn.homecare.common.config;

import java.net.URI;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import vn.homecare.common.storage.FileStorageService;
import vn.homecare.common.storage.StorageProperties;

/** {@link FileStorageService} for services that declare {@code homecare.storage.endpoint} (path-style S3). */
@AutoConfiguration
@ConditionalOnClass(S3Client.class)
@ConditionalOnProperty(prefix = "homecare.storage", name = "endpoint")
@EnableConfigurationProperties(StorageProperties.class)
public class CommonStorageAutoConfiguration {

    @Bean
    public S3Presigner s3Presigner(StorageProperties properties) {
        StaticCredentialsProvider credentials = StaticCredentialsProvider.create(
                testCredentials(properties.accessKeyId(), properties.secretAccessKey()));
        S3Configuration pathStyle =
                S3Configuration.builder().pathStyleAccessEnabled(true).build();
        return S3Presigner.builder()
                .endpointOverride(URI.create(
                        properties.publicEndpoint() == null ? properties.endpoint() : properties.publicEndpoint()))
                .region(Region.of(properties.region()))
                .credentialsProvider(credentials)
                .serviceConfiguration(pathStyle)
                .build();
    }

    @Bean
    public FileStorageService fileStorageService(StorageProperties properties, S3Presigner presigner) {
        StaticCredentialsProvider credentials = StaticCredentialsProvider.create(
                testCredentials(properties.accessKeyId(), properties.secretAccessKey()));
        S3Configuration pathStyle =
                S3Configuration.builder().pathStyleAccessEnabled(true).build();
        S3Client client = S3Client.builder()
                .endpointOverride(URI.create(properties.endpoint()))
                .region(Region.of(properties.region()))
                .credentialsProvider(credentials)
                .serviceConfiguration(pathStyle)
                .build();
        return new FileStorageService(client, presigner);
    }

    private static AwsBasicCredentials testCredentials(String accessKeyId, String secretAccessKey) {
        if (accessKeyId == null || accessKeyId.isBlank()) {
            return AwsBasicCredentials.create("test", "test");
        }
        return AwsBasicCredentials.create(accessKeyId, secretAccessKey == null ? "" : secretAccessKey);
    }
}

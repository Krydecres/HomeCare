package vn.homecare.carerecord.client;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

/** Thực hiện thật ObjectStorageClient qua S3Presigner (Garage/MinIO, S3-compatible). */
@Component
@Profile("!stub")
@ConditionalOnProperty(name = "homecare.storage.endpoint")
public class S3ObjectStorageClient implements ObjectStorageClient {

    private final S3Presigner presigner;
    private final String bucket;

    public S3ObjectStorageClient(
            S3Presigner presigner, @Value("${homecare.storage.bucket:homecare-private}") String bucket) {
        this.presigner = presigner;
        this.bucket = bucket;
    }

    @Override
    public String presignedUploadUrl(String fileKey) {
        PresignedPutObjectRequest presigned = presigner.presignPutObject(r -> r.signatureDuration(
                        Duration.ofMinutes(10))
                .putObjectRequest(
                        PutObjectRequest.builder().bucket(bucket).key(fileKey).build()));
        return presigned.url().toString();
    }
}

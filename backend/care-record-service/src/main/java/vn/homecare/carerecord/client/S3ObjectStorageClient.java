package vn.homecare.carerecord.client;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.homecare.common.storage.FileStorageService;

/** ObjectStorageClient dùng FileStorageService chung (Garage/MinIO, S3-compatible). */
@Component
@Profile("!stub")
@ConditionalOnProperty(name = "homecare.storage.endpoint")
public class S3ObjectStorageClient implements ObjectStorageClient {

    private static final Duration UPLOAD_VALIDITY = Duration.ofMinutes(10);

    private final FileStorageService fileStorage;
    private final String bucket;

    public S3ObjectStorageClient(
            FileStorageService fileStorage, @Value("${homecare.storage.bucket:homecare-private}") String bucket) {
        this.fileStorage = fileStorage;
        this.bucket = bucket;
    }

    @Override
    public String presignedUploadUrl(String fileKey) {
        return fileStorage.presignedPutUrl(bucket, fileKey, UPLOAD_VALIDITY);
    }
}

package vn.homecare.carerecord.client;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Sinh presigned URL tải lên object storage (MinIO/S3). */
public interface ObjectStorageClient {

    /** Trả về presigned URL upload cho fileKey. */
    String presignedUploadUrl(String fileKey);
}

@Component
@Profile("stub")
class StubObjectStorageClient implements ObjectStorageClient {

    @Override
    public String presignedUploadUrl(String fileKey) {
        return "http://localhost:9000/uploads/" + fileKey;
    }
}

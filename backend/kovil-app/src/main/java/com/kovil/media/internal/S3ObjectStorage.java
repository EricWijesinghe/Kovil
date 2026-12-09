package com.kovil.media.internal;

import com.kovil.shared.http.OutboundTimeouts;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

/** S3 adapter. Presigned URLs are the only way clients touch the bucket. */
final class S3ObjectStorage implements ObjectStorage {

  private static final int HTTP_NOT_FOUND = 404;

  private final String bucket;
  private final S3Client s3;
  private final S3Presigner presigner;

  S3ObjectStorage(String bucket, S3Client s3, S3Presigner presigner) {
    this.bucket = bucket;
    this.s3 = s3;
    this.presigner = presigner;
  }

  @Override
  public boolean enabled() {
    return true;
  }

  @Override
  public String presignPut(String key, String contentType, long contentLength, Duration ttl) {
    PutObjectRequest put =
        PutObjectRequest.builder()
            .bucket(bucket)
            .key(key)
            .contentType(contentType)
            .contentLength(contentLength)
            .build();
    PutObjectPresignRequest request =
        PutObjectPresignRequest.builder().signatureDuration(ttl).putObjectRequest(put).build();
    return presigner.presignPutObject(request).url().toString();
  }

  @Override
  public String presignGet(String key, Duration ttl) {
    GetObjectRequest get = GetObjectRequest.builder().bucket(bucket).key(key).build();
    GetObjectPresignRequest request =
        GetObjectPresignRequest.builder().signatureDuration(ttl).getObjectRequest(get).build();
    return presigner.presignGetObject(request).url().toString();
  }

  @Override
  public String presignGetNoStore(String key, Duration ttl) {
    GetObjectRequest get =
        GetObjectRequest.builder().bucket(bucket).key(key).responseCacheControl("no-store").build();
    GetObjectPresignRequest request =
        GetObjectPresignRequest.builder().signatureDuration(ttl).getObjectRequest(get).build();
    return presigner.presignGetObject(request).url().toString();
  }

  @Override
  public Optional<StoredObject> head(String key) {
    try {
      HeadObjectResponse head =
          s3.headObject(HeadObjectRequest.builder().bucket(bucket).key(key).build());
      return Optional.of(new StoredObject(head.contentLength(), head.contentType()));
    } catch (S3Exception e) {
      if (e.statusCode() == HTTP_NOT_FOUND) {
        return Optional.empty();
      }
      throw e;
    }
  }

  @Override
  public byte[] read(String key) {
    ResponseBytes<GetObjectResponse> bytes =
        s3.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(key).build());
    return bytes.asByteArray();
  }

  @Override
  public void write(String key, byte[] bytes, String contentType) {
    PutObjectRequest put =
        PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType).build();
    s3.putObject(put, RequestBody.fromBytes(bytes));
  }

  @Override
  public void delete(String key) {
    s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
  }

  /** Endpoint is set only for MinIO or other S3-compatible local stores (path-style addressing). */
  static S3ObjectStorage create(MediaProperties props) {
    var s3 =
        S3Client.builder()
            .region(region(props))
            .overrideConfiguration(OutboundTimeouts.sdk(OutboundTimeouts.SDK_TRANSFER_ATTEMPT));
    var presigner = S3Presigner.builder().region(region(props));
    if (props.endpoint() != null && !props.endpoint().isBlank()) {
      URI uri = URI.create(props.endpoint());
      s3.endpointOverride(uri).forcePathStyle(true);
      presigner.endpointOverride(uri);
    }
    return new S3ObjectStorage(props.bucket(), s3.build(), presigner.build());
  }

  private static Region region(MediaProperties props) {
    return Region.of(props.region());
  }
}

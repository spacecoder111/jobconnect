package com.jobconnect.config;

import com.jobconnect.service.LocalStorageService;
import com.jobconnect.service.S3StorageService;
import com.jobconnect.service.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

import java.net.URI;

@Configuration
public class StorageConfig {

    private static final Logger log = LoggerFactory.getLogger(StorageConfig.class);

    @Bean
    public StorageService storageService(AppProperties props) {
        String provider = props.storage().provider();
        if ("s3".equalsIgnoreCase(provider)) {
            AppProperties.Storage.S3 s3 = props.storage().s3();
            S3ClientBuilder builder = S3Client.builder()
                    .region(Region.of(s3.region() == null || s3.region().isBlank() ? "us-east-1" : s3.region()));
            if (s3.accessKey() != null && !s3.accessKey().isBlank()
                    && s3.secretKey() != null && !s3.secretKey().isBlank()) {
                builder.credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(s3.accessKey(), s3.secretKey())
                ));
            }
            if (s3.endpoint() != null && !s3.endpoint().isBlank()) {
                builder.endpointOverride(URI.create(s3.endpoint())).forcePathStyle(true);
            }
            log.info("Configured S3/R2 StorageService with bucket={}", s3.bucket());
            return new S3StorageService(builder.build(), s3.bucket());
        }
        log.info("Configured LocalStorageService at dir={}", props.storage().localDir());
        return new LocalStorageService(props.storage().localDir());
    }
}

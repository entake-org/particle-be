package io.entake.particle.aws.config;

import io.entake.particle.aws.services.AmazonS3Service;
import io.entake.particle.aws.services.impl.AmazonS3ServiceImpl;
import junit.framework.TestCase;
import org.springframework.core.env.Environment;
import software.amazon.awssdk.services.s3.S3Client;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class AWSConfigTest extends TestCase {

    public void testCreatesS3ClientForConfiguredRegion() {
        Environment environment = mock(Environment.class);
        when(environment.getRequiredProperty("aws.s3.bucket.region")).thenReturn("us-east-1");
        AWSConfig configuration = new AWSConfig(environment);

        try (S3Client client = configuration.s3Client()) {
            assertNotNull(client);
            assertEquals("s3", client.serviceName());
        }
    }

    public void testCreatesS3ServiceAroundProvidedClient() {
        S3Client client = mock(S3Client.class);
        AmazonS3Service service = new AWSConfig(mock(Environment.class)).amazonS3Service(client);

        assertTrue(service instanceof AmazonS3ServiceImpl);
    }
}
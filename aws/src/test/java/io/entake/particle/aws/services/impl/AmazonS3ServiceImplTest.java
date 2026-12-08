package io.entake.particle.aws.services.impl;

import junit.framework.TestCase;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;

public class AmazonS3ServiceImplTest extends TestCase {

    public void testGetDocumentFromS3ClosesResponseStream() throws Exception {
        CloseTrackingInputStream inputStream = new CloseTrackingInputStream("document".getBytes(StandardCharsets.UTF_8));
        AmazonS3ServiceImpl service = serviceReturning(inputStream);

        byte[] result = service.getDocumentFromS3("bucket", "document-key");

        assertEquals("document", new String(result, StandardCharsets.UTF_8));
        assertTrue(inputStream.isClosed());
    }

    private AmazonS3ServiceImpl serviceReturning(CloseTrackingInputStream inputStream) {
        ResponseInputStream<GetObjectResponse> response = new ResponseInputStream<>(
                GetObjectResponse.builder().build(),
                AbortableInputStream.create(inputStream, () -> {}));
        S3Client s3Client = (S3Client) Proxy.newProxyInstance(
                S3Client.class.getClassLoader(),
                new Class<?>[]{S3Client.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getObject") && method.getParameterCount() == 1) {
                        return response;
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        return new AmazonS3ServiceImpl(s3Client);
    }

    private static class CloseTrackingInputStream extends ByteArrayInputStream {
        private boolean closed;

        private CloseTrackingInputStream(byte[] content) {
            super(content);
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }

        private boolean isClosed() {
            return closed;
        }
    }

}
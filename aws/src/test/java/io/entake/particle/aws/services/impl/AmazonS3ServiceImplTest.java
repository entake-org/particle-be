package io.entake.particle.aws.services.impl;

import junit.framework.TestCase;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class AmazonS3ServiceImplTest extends TestCase {

    public void testGetDocumentFromS3ClosesResponseStream() throws Exception {
        CloseTrackingInputStream inputStream = new CloseTrackingInputStream("document".getBytes(StandardCharsets.UTF_8));
        AmazonS3ServiceImpl service = serviceReturning(inputStream);

        byte[] result = service.getDocumentFromS3("bucket", "document-key");

        assertEquals("document", new String(result, StandardCharsets.UTF_8));
        assertTrue(inputStream.isClosed());
    }

    public void testDownloadWrapsS3ErrorsAsIoException() {
        S3Client s3Client = mock(S3Client.class);
        when(s3Client.getObject(any(software.amazon.awssdk.services.s3.model.GetObjectRequest.class)))
                .thenThrow(S3Exception.builder().message("failed").statusCode(500).build());

        try {
            new AmazonS3ServiceImpl(s3Client).getDocumentFromS3("bucket", "key");
            fail("Expected the S3 error to be wrapped");
        } catch (IOException expected) {
            assertTrue(expected.getCause() instanceof S3Exception);
        }
    }

    public void testDownloadWrapsResponseStreamIOException() {
        InputStream inputStream = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("stream failed");
            }
        };

        try {
            serviceReturning(inputStream).getDocumentFromS3("bucket", "key");
            fail("Expected the response stream error to be wrapped");
        } catch (IOException expected) {
            assertTrue(expected.getCause() instanceof IOException);
            assertEquals("stream failed", expected.getCause().getMessage());
        }
    }

    public void testUploadSendsContentTypeAndDocumentBody() throws Exception {
        S3Client s3Client = mock(S3Client.class);
        when(s3Client.putObject(any(PutObjectRequest.class), any(software.amazon.awssdk.core.sync.RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().build());
        MultipartFile file = multipartFile();

        new AmazonS3ServiceImpl(s3Client).uploadDocumentToS3(file, "bucket", "key");

        org.mockito.ArgumentCaptor<PutObjectRequest> request = org.mockito.ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(request.capture(), any(software.amazon.awssdk.core.sync.RequestBody.class));
        assertEquals("bucket", request.getValue().bucket());
        assertEquals("key", request.getValue().key());
        assertEquals("application/pdf", request.getValue().contentType());
    }

    public void testUploadWithAclSetsPublicReadOnlyWhenRequested() throws Exception {
        S3Client s3Client = mock(S3Client.class);
        when(s3Client.putObject(any(PutObjectRequest.class), any(software.amazon.awssdk.core.sync.RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().build());
        AmazonS3ServiceImpl service = new AmazonS3ServiceImpl(s3Client);

        service.uploadDocumentToS3WithAcls(multipartFile(), "bucket", "public-key", true);
        service.uploadDocumentToS3WithAcls(multipartFile(), "bucket", "private-key", false);

        org.mockito.ArgumentCaptor<PutObjectRequest> request = org.mockito.ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client, org.mockito.Mockito.times(2)).putObject(request.capture(), any(software.amazon.awssdk.core.sync.RequestBody.class));
        assertEquals(software.amazon.awssdk.services.s3.model.ObjectCannedACL.PUBLIC_READ, request.getAllValues().get(0).acl());
        assertNull(request.getAllValues().get(1).acl());
    }

    public void testUploadWrapsS3ErrorsAsIoException() throws Exception {
        S3Client s3Client = mock(S3Client.class);
        when(s3Client.putObject(any(PutObjectRequest.class), any(software.amazon.awssdk.core.sync.RequestBody.class)))
                .thenThrow(S3Exception.builder().message("failed").statusCode(500).build());

        try {
            new AmazonS3ServiceImpl(s3Client).uploadDocumentToS3(multipartFile(), "bucket", "key");
            fail("Expected the S3 error to be wrapped");
        } catch (IOException expected) {
            assertTrue(expected.getCause() instanceof S3Exception);
        }
    }

    public void testDeleteUsesBucketAndDocumentKey() {
        S3Client s3Client = mock(S3Client.class);

        new AmazonS3ServiceImpl(s3Client).deleteDocumentFromS3("bucket", "key");

        org.mockito.ArgumentCaptor<DeleteObjectRequest> request = org.mockito.ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3Client).deleteObject(request.capture());
        assertEquals("bucket", request.getValue().bucket());
        assertEquals("key", request.getValue().key());
    }

    private MultipartFile multipartFile() throws Exception {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getContentType()).thenReturn("application/pdf");
        when(file.getBytes()).thenReturn("file contents".getBytes(StandardCharsets.UTF_8));
        return file;
    }

    private AmazonS3ServiceImpl serviceReturning(InputStream inputStream) {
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
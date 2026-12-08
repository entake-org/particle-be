package io.entake.particle.exceptions;

import junit.framework.TestCase;
import org.springframework.http.HttpStatus;

public class ExceptionConstructorsTest extends TestCase {

    public void testDefaultAndMessageConstructors() {
        assertNull(new BadDataException().getMessage());
        assertEquals("bad data", new BadDataException("bad data").getMessage());
        assertNull(new BadRequestException().getMessage());
        assertEquals("bad request", new BadRequestException("bad request").getMessage());
        assertEquals("conflict", new ConflictException("conflict").getMessage());
        assertNull(new ForbiddenException().getMessage());
        assertEquals("forbidden", new ForbiddenException("forbidden").getMessage());
        assertNull(new InternalServerException().getMessage());
        assertEquals("internal", new InternalServerException("internal").getMessage());
        assertNull(new NotFoundException().getMessage());
        assertEquals("missing", new NotFoundException("missing").getMessage());
        assertNull(new RequestTimeOutException().getMessage());
        assertEquals("timeout", new RequestTimeOutException("timeout").getMessage());
        assertNull(new UnauthorizedException().getMessage());
        assertEquals("unauthorized", new UnauthorizedException("unauthorized").getMessage());
        assertNull(new UnsupportedMediaTypeException().getMessage());
        assertEquals("unsupported", new UnsupportedMediaTypeException("unsupported").getMessage());
    }

    public void testGenericRestExceptionRetainsHttpStatusAndOptionalMessage() {
        GenericRestException withoutMessage = new GenericRestException(HttpStatus.CONFLICT);
        GenericRestException withMessage = new GenericRestException(HttpStatus.BAD_REQUEST, "invalid");

        assertEquals(HttpStatus.CONFLICT, withoutMessage.getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, withMessage.getStatus());
        assertEquals("invalid", withMessage.getMessage());
    }
}
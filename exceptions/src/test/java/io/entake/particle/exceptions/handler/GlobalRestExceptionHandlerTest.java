package io.entake.particle.exceptions.handler;

import io.entake.particle.exceptions.model.JsonResponseDTO;
import jakarta.servlet.http.HttpServletResponse;
import junit.framework.TestCase;
import org.springframework.core.MethodParameter;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.WebRequest;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.ObjectMapper;

import javax.xml.datatype.DatatypeConfigurationException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

public class GlobalRestExceptionHandlerTest extends TestCase {

	public void testCheckedDatatypeConfigurationExceptionMapsToServiceUnavailable() throws Exception {
		ResponseEntity<Object> response = handler().handleServiceUnavailableException(
				new DatatypeConfigurationException("service unavailable"), webRequest(), httpServletResponse());

		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
	}

	public void testCheckedExceptionMapsThroughFallbackHandler() throws Exception {
		ResponseEntity<Object> response = handler().fallbackExceptionHandler(
				new Exception("checked exception"), webRequest(), httpServletResponse());

		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
		assertEquals("An unexpected error has occurred. Please try again later.", responseBody(response).getMessage());
	}

	public void testValidationErrorUsesGlobalErrorMessage() throws Exception {
		BindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
		bindingResult.reject("invalid.object", "Global validation error");
		MethodArgumentNotValidException exception = validationException(bindingResult);

		ResponseEntity<Object> response = handler().processValidationError(exception, webRequest(), httpServletResponse());

		assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
		assertEquals("Global validation error", responseBody(response).getMessage());
	}

	public void testValidationWithoutErrorsFallsBackToExceptionMessage() throws Exception {
		BindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
		MethodArgumentNotValidException exception = validationException(bindingResult);

		ResponseEntity<Object> response = handler().processValidationError(exception, webRequest(), httpServletResponse());

		assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
		assertEquals(exception.getMessage(), responseBody(response).getMessage());
	}

	public void testUnreadableJsonWithDatabindCauseMapsToBadRequest() {
		HttpMessageNotReadableException exception = new HttpMessageNotReadableException(
				"Unreadable JSON", invalidDataBindException(), null);

		ResponseEntity<Object> response = handler().handleHttpMessageNotReadableException(
				exception, webRequest(), httpServletResponse());

		assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
	}

	private DatabindException invalidDataBindException() {
		try {
			new ObjectMapper().readValue("{\"value\":[]}", Integer.class);
		} catch (DatabindException exception) {
			return exception;
		}

		fail("Expected invalid input to produce a databind exception");
		return null;
	}

	public void testUnreadableJsonWithoutDatabindCauseMapsToBadRequest() {
		HttpMessageNotReadableException exception = new HttpMessageNotReadableException(
				"Unreadable request body", (org.springframework.http.HttpInputMessage) null);

		ResponseEntity<Object> response = handler().handleHttpMessageNotReadableException(
				exception, webRequest(), httpServletResponse());

		assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
	}

	private MethodArgumentNotValidException validationException(BindingResult bindingResult) throws NoSuchMethodException {
		Method targetMethod = getClass().getDeclaredMethod("validationTarget", Object.class);
		return new MethodArgumentNotValidException(new MethodParameter(targetMethod, 0), bindingResult);
	}

	private void validationTarget(Object target) {
	}

	private GlobalRestExceptionHandler handler() {
		return new GlobalRestExceptionHandler(new StandardEnvironment());
	}

	private WebRequest webRequest() {
		return (WebRequest) Proxy.newProxyInstance(
				WebRequest.class.getClassLoader(),
				new Class<?>[]{WebRequest.class},
				(proxy, method, args) -> {
					if (method.getName().equals("getHeader")) {
						return "https://example.test";
					}
					return null;
				});
	}

	private HttpServletResponse httpServletResponse() {
		return (HttpServletResponse) Proxy.newProxyInstance(
				HttpServletResponse.class.getClassLoader(),
				new Class<?>[]{HttpServletResponse.class},
				(proxy, method, args) -> method.getName().equals("isCommitted") ? false : null);
	}

	private JsonResponseDTO responseBody(ResponseEntity<?> response) {
		return (JsonResponseDTO) response.getBody();
	}
}
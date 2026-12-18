package io.entake.particle.core.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriTemplate;

/**
 * If you'd like to achieve client-side caching for certain endpoints you can leverage this Filter's capabilities to
 * do so. In any property, set the cacheable.uris (comma-delimited), as well as the cacheable.max.age (minutes). URI
 * templates must include the context path, if one is configured. If you just provide uris, the max age will default
 * to 1 day. Only unauthenticated GET and HEAD requests are cached, and their responses are marked private. Only add
 * endpoints to the allowlist if their responses are safe for private client-side caching.
 *
 * Be cautious about setting a long max-age, as this will cause the browser to cache an old version of potentially
 * dynamic data and can cause unexpected behavior for users of your application.
 *
 * @author ndimola
 */
@Component
public class CacheControlFilter extends AbstractFilter {

	private static final String CACHE_CONTROL_HEADER = "Cache-Control";
	private static final String NO_STORE = "no-store";
	private static final String PRIVATE_MAX_AGE_BASE = "private, max-age=";
	private static final String MAX_AGE_DEFAULT = "1440";

	private static final String CACHEABLE_URIS_PROPERTY = "cacheable.uris";
	private static final String MAX_AGE_PROPERTY = "cacheable.max.age";

	private Environment environment;

	@Autowired
	void setEnvironment(Environment environment) {
		this.environment = environment;
	}

	@Override
	protected void doFilterImpl(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain) {
		String cacheableUris = environment.getProperty(CACHEABLE_URIS_PROPERTY);
		HttpServletRequest request = (HttpServletRequest) servletRequest;
		HttpServletResponse response = (HttpServletResponse) servletResponse;

		boolean cacheOn = StringUtils.isNotBlank(cacheableUris)
				&& isSafeMethod(request.getMethod())
				&& !isPersonalizedRequest(request)
				&& matchUri(cacheableUris, request.getRequestURI());
		setCacheControl(response, cacheOn);
	}

	private boolean isSafeMethod(String method) {
		return "GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method);
	}

	private boolean isPersonalizedRequest(HttpServletRequest request) {
		return request.getUserPrincipal() != null
				|| StringUtils.isNotBlank(request.getAuthType())
				|| StringUtils.isNotBlank(request.getHeader("Authorization"))
				|| StringUtils.isNotBlank(request.getHeader("Cookie"));
	}

	private boolean matchUri(String cacheableUris, String requestUri) {
		boolean match = false;
		String[] cacheableUriList = cacheableUris.split(",");

		for (String uri : cacheableUriList) {
			UriTemplate template = new UriTemplate(uri.trim());
			match = template.matches(requestUri);

			if (match) {
				break;
			}
		}

		return match;
	}

	private void setCacheControl(HttpServletResponse response, boolean cacheOn) {
		if (!cacheOn) {
			response.setHeader(CACHE_CONTROL_HEADER, NO_STORE);
			return;
		}

		response.setHeader(CACHE_CONTROL_HEADER, PRIVATE_MAX_AGE_BASE + getMaxAgeInSeconds());
	}

	private long getMaxAgeInSeconds() {
		String maxAgeMinutes = environment.getProperty(MAX_AGE_PROPERTY);
		if (StringUtils.isBlank(maxAgeMinutes)) {
			maxAgeMinutes = MAX_AGE_DEFAULT;
		}

		long minutes;
		try {
			minutes = Long.parseLong(maxAgeMinutes.trim());
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException(MAX_AGE_PROPERTY + " must be a non-negative number of minutes", e);
		}
		if (minutes < 0) {
			throw new IllegalArgumentException(MAX_AGE_PROPERTY + " must be a non-negative number of minutes");
		}

		try {
			return Math.multiplyExact(minutes, 60);
		} catch (ArithmeticException e) {
			throw new IllegalArgumentException(MAX_AGE_PROPERTY + " is too large to convert to seconds", e);
		}
	}

}

package io.entake.particle.core.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import junit.framework.TestCase;

import java.io.IOException;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class AbstractFilterTest extends TestCase {

    public void testRunsFilterImplementationBeforeContinuingChain() throws Exception {
        TrackingFilter filter = new TrackingFilter();
        ServletRequest request = mock(ServletRequest.class);
        ServletResponse response = mock(ServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        filter.init(mock(FilterConfig.class));
        filter.doFilter(request, response, chain);
        filter.destroy();

        assertTrue(filter.called);
        verify(chain).doFilter(request, response);
    }

    private static class TrackingFilter extends AbstractFilter {
        private boolean called;

        @Override
        protected void doFilterImpl(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException {
            called = true;
        }
    }
}
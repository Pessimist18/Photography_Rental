package com.photography.rental.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SpaFallbackFilterTest {

    private final SpaFallbackFilter filter = new SpaFallbackFilter();

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @Mock
    private RequestDispatcher requestDispatcher;

    @Test
    void forwardsFrontendHistoryRouteToIndex() throws Exception {
        mockRequest("/admin/orders");
        when(request.getRequestDispatcher("/index.html")).thenReturn(requestDispatcher);

        filter.doFilter(request, response, filterChain);

        verify(requestDispatcher).forward(request, response);
        verifyNoInteractions(filterChain);
    }

    @Test
    void doesNotForwardUnknownApiRoute() throws Exception {
        mockRequest("/api/not-exists");

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(requestDispatcher);
    }

    @Test
    void doesNotForwardStaticAsset() throws Exception {
        mockRequest("/assets/index-123.js");

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(requestDispatcher);
    }

    private void mockRequest(String path) {
        when(request.getMethod()).thenReturn("GET");
        when(request.getRequestURI()).thenReturn(path);
        when(request.getContextPath()).thenReturn("");
        when(request.getDispatcherType()).thenReturn(DispatcherType.REQUEST);
    }
}

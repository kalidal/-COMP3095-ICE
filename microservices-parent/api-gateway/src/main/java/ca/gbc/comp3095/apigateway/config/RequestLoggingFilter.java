package ca.gbc.comp3095.apigateway.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class RequestLoggingFilter implements Filter {

    /**
     * The core method of the filter, which logs each incoming request before passing it down the filter chain.
     * It logs the HTTP method, request URI, and the remote IP address of the requester.
     *
     * @param request  the incoming servlet request
     * @param servletResponse the outgoing servlet response
     * @param filterChain    the filter chain to pass the request/response pair to the next filter in the chain
     * @throws IOException      if an I/O error occurs during filtering
     * @throws ServletException if a servlet error occurs
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse servletResponse, FilterChain filterChain)
            throws IOException, ServletException {

        log.debug("RequestLoggingFilter is executing...");

        HttpServletRequest httpServletRequest = (HttpServletRequest) request;

        log.info("Incoming request: Method = {}, URI = {}, Remote Address = {}",
                httpServletRequest.getMethod(),
                httpServletRequest.getRequestURI(),
                httpServletRequest.getRemoteAddr());

        // Pass the request to the next filter in the chain
        filterChain.doFilter(request, servletResponse);
    }

    /**
     * Cleans up any resources held by the filter when it is taken out of service.
     * Logs a message indicating the end of the filter lifecycle.
     */
    @Override
    public void destroy() {
        Filter.super.destroy();
        log.info("Destroying RequestLoggingFilter...");
    }

}

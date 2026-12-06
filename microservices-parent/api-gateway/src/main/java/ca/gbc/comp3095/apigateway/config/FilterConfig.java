package ca.gbc.comp3095.apigateway.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FilterConfig {

    /**
     * Configures a FilterRegistrationBean for the RequestLoggingFilter.
     * This method sets up the filter to log details of incoming HTTP requests.
     *
     * @return FilterRegistrationBean configured with the RequestLoggingFilter
     */
    @Bean
    public FilterRegistrationBean<RequestLoggingFilter> loggingFilter() {
        // Create a new FilterRegistrationBean to register the RequestLoggingFilter
        FilterRegistrationBean<RequestLoggingFilter> registrationBean = new FilterRegistrationBean<>();

        // Set the filter instance to be used (RequestLoggingFilter)
        registrationBean.setFilter(new RequestLoggingFilter());
        // Apply the filter to all URL patterns in the application
        registrationBean.addUrlPatterns("/*");

        // Return the configured registration bean
        return registrationBean;
    }
}

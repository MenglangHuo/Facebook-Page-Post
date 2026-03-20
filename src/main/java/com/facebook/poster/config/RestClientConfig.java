package com.facebook.poster.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import java.net.http.HttpClient;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Configuration for Spring 6 {@link RestClient}.
 *
 * <p>We use {@code RestClient} (synchronous, fluent) over WebFlux because:
 * <ul>
 *   <li>No reactive overhead needed for this use-case (simple CRUD posts).</li>
 *   <li>Cleaner multipart file handling without reactor types.</li>
 *   <li>Easier error extraction from {@code ClientHttpResponse}.</li>
 * </ul>
 * </p>
 *
 * <p>A second, dedicated {@code multipartRestClient} is provided for large file uploads
 * with increased timeouts.</p>
 */
@Configuration
@RequiredArgsConstructor
@Slf4j
public class RestClientConfig {

    private final FacebookProperties facebookProperties;

    // -----------------------------------------------------------------------
    // Standard REST client — used for JSON / form posts
    // -----------------------------------------------------------------------

    @Bean
    public RestClient facebookRestClient() {
        return RestClient.builder()
                .baseUrl(facebookProperties.getVersionedBaseUrl())
                .requestInterceptor(loggingInterceptor())
                .build();
    }

    // -----------------------------------------------------------------------
    // Multipart REST client — used for photo/video binary uploads
    // Higher timeouts to handle large payloads (up to 500 MB).
    // -----------------------------------------------------------------------

    @Bean
    public RestClient multipartRestClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofMinutes(15));

        return RestClient.builder()
                .baseUrl(facebookProperties.getVersionedBaseUrl())
                .requestFactory(factory)
                .requestInterceptor(loggingInterceptor())
                .build();
    }

    // -----------------------------------------------------------------------
    // Request/Response logging interceptor
    // -----------------------------------------------------------------------

    private ClientHttpRequestInterceptor loggingInterceptor() {
        return (request, body, execution) -> {
            log.debug("→ [Graph API] {} {} | body-size={} bytes",
                    request.getMethod(), request.getURI(), body.length);

            var response = execution.execute(request, body);

            log.debug("← [Graph API] status={} content-type={}",
                    response.getStatusCode(), response.getHeaders().getContentType());

            return response;
        };
    }
}

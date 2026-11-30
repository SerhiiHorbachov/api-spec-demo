package com.tokenkeepers.gym;

import com.tokenkeepers.gym.client.analytics.TrainingLogsApi;   // GENERATED @HttpExchange interface
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.time.Duration;

/**
 * The generated TrainingLogsApi is only an interface.
 * Here Spring creates the implementation: every method call becomes an HTTP request.
 */
@Configuration
public class AnalyticsClientConfig {

    @Bean
    TrainingLogsApi trainingLogsApi(RestClient.Builder builder,   // Spring Boot's builder: same JSON settings as the rest of the app
                                    @Value("${analytics.base-url}") String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        RestClient restClient = builder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();

        return HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(TrainingLogsApi.class);
    }
}

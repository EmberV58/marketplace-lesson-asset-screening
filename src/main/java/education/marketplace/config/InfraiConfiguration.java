package education.marketplace.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import education.marketplace.client.InfraiImageClient;
import education.marketplace.client.InfraiModerationClient;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InfraiConfiguration {
    @Bean
    OpenAIClient openAIClient(
            @Value("${infrai.api-key}") String apiKey,
            @Value("${infrai.base-url}") String baseUrl) {
        return OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .maxRetries(3)
                .build();
    }

    @Bean
    InfraiModerationClient moderationClient(OpenAIClient client) {
        return new InfraiModerationClient(client);
    }

    @Bean
    InfraiImageClient imageClient(
            @Value("${infrai.api-key}") String apiKey,
            @Value("${infrai.base-url}") String baseUrl,
            ObjectMapper mapper) {
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        return new InfraiImageClient(http, mapper, baseUrl, apiKey, Thread::sleep);
    }
}

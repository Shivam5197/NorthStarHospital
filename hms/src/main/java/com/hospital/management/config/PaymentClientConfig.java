package com.hospital.management.config;

import com.hospital.management.integration.paymentgateway.PaymentGatewayProperties;
import io.netty.channel.ChannelOption;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
public class PaymentClientConfig {
    @Bean
    WebClient paymentWebClient(PaymentGatewayProperties properties) {
        Duration read = properties.getReadTimeout() == null ? Duration.ofSeconds(10) : properties.getReadTimeout();
        int connectMs = (int) (properties.getConnectTimeout() == null ? 3000 : properties.getConnectTimeout().toMillis());
        HttpClient http = HttpClient.create()
                .responseTimeout(read)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectMs);
        return WebClient.builder()
                .baseUrl(properties.getBaseUrl())
                .clientConnector(new ReactorClientHttpConnector(http))
                .defaultHeader(properties.getApiKeyHeader(), properties.getApiKey())
                .build();
    }
}

package com.sonet.bpm.config;

import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.impl.oauth.OAuthCredentialsProvider;
import io.camunda.zeebe.client.impl.oauth.OAuthCredentialsProviderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("lab")
public class ZeebeConfig {

  @Value("${zeebe-env.client-id}")
  private String clientId;

  @Value("${zeebe-env.client-secret}")
  private String clientSecret;

  @Value("${zeebe-env.grant_type}")
  private String grantType;

  @Value("${zeebe-env.authorization-server-url}")
  private String authorizationServerUrl;

  @Value("${zeebe-env.grpc}")
  private String grpcAddress;

  @Value("${zeebe-env.audience}")
  private String audience;

  //  @Value("${zeebe-env.cert-path}")
  //  private String certPath;

  private ZeebeClient zeebeClient;

  @Bean
  @Primary
  public ZeebeClient ZeebeClient() {
    String cleanedGrpcAddress = grpcAddress.replaceFirst("^(https?://)", "");
    OAuthCredentialsProvider credentialsProvider =
        new OAuthCredentialsProviderBuilder()
            .clientId(clientId)
            .clientSecret(clientSecret)
            .audience(audience)
            .authorizationServerUrl(authorizationServerUrl)
            .build();
    this.zeebeClient =
        ZeebeClient.newClientBuilder()
            .gatewayAddress(cleanedGrpcAddress)
            .usePlaintext()
            .credentialsProvider(credentialsProvider)
            .build();
    return this.zeebeClient;
  }
}

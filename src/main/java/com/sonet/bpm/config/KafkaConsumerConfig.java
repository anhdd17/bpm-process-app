package com.sonet.bpm.config;

import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.util.backoff.FixedBackOff;

@Slf4j
@EnableKafka
@Configuration
public class KafkaConsumerConfig {
  @Autowired private final KafkaConfig kafkaConfig;

  public KafkaConsumerConfig(KafkaConfig kafkaConfig) {
    this.kafkaConfig = kafkaConfig;
  }

  @Bean
  public ConsumerFactory<String, HashMap<String, Object>> consumerFactory() {
    JsonDeserializer<HashMap<String, Object>> deserializer = new JsonDeserializer<>();
    deserializer.addTrustedPackages("*");

    Map<String, Object> configProps = new HashMap<>();
    configProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaConfig.getBootstrapServers());
    //    configProps.put(ConsumerConfig.GROUP_ID_CONFIG, kafkaConfig.getConsumer().getGroupId());
    configProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
    configProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, deserializer);

    return new DefaultKafkaConsumerFactory<>(configProps, new StringDeserializer(), deserializer);
  }

  @Bean
  public ConcurrentKafkaListenerContainerFactory<String, HashMap<String, Object>>
      kafkaListenerContainerFactory() {
    var factory = new ConcurrentKafkaListenerContainerFactory<String, HashMap<String, Object>>();
    factory.setConsumerFactory(consumerFactory());

    // Chỉ retry, không gửi DLT
    var errorHandler =
        new DefaultErrorHandler(new FixedBackOff(5000L, 3)); // Retry 3 lần, cách nhau 5s

    errorHandler.setRetryListeners(
        (record, ex, attempt) ->
            log.warn(
                "Retry #{} for message key={}, reason={}", attempt, record.key(), ex.getMessage()));

    factory.setCommonErrorHandler(errorHandler);

    return factory;
  }
  //  @Bean
  //  public ConcurrentKafkaListenerContainerFactory<String, HashMap<String, Object>>
  //  kafkaListenerContainerFactory(KafkaTemplate<String, Object> kafkaTemplate) {
  //    ConcurrentKafkaListenerContainerFactory<String, HashMap<String, Object>> factory =
  //            new ConcurrentKafkaListenerContainerFactory<>();
  //
  //    factory.setConsumerFactory(consumerFactory());
  //    // Recoverer có log khi đẩy vào DLT
  //    DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
  //            kafkaTemplate,
  //            (record, ex) -> {
  //              log.error("📤 Sending to DLT due to error: {}", ex.getMessage());
  //              String originalTopic = record.topic();
  //              return new TopicPartition(originalTopic + ".DLT", record.partition());
  //            }
  //    );
  //    // Optional: Gửi log nếu recoverer fail
  //    recoverer.setFailIfSendResultIsError(true);
  //    // Retry 3 lần, cách nhau 5 giây
  //    DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, new
  // FixedBackOff(5000L, 3));
  //    //Optional: Log khi retry
  //    errorHandler.setRetryListeners((record, ex, deliveryAttempt) ->
  //            log.warn("🔁 Retry attempt {} for message: {}, reason: {}", deliveryAttempt,
  // record.value(), ex.getMessage())
  //    );
  //
  //    factory.setCommonErrorHandler(errorHandler);
  //
  //    return factory;
  //  }
}

package com.fileioVideoSlice.rabbit;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;

@Configuration
public class RabbitConfig {
  public static final String EXCHANGE = "video_exchange";
  public static final String QUEUE_TRANSCODE = "video_transcode_queue";
  public static final String ROUTING_KEY = "transcode.task";
  public static final String DEAD_LETTER_EXCHANGE = "video_dead_letter_exchange";
  public static final String DEAD_LETTER_QUEUE = "video_transcode_dead_letter_queue";
  public static final String DEAD_LETTER_ROUTING_KEY = "transcode.task.dead";

  @Bean
  public DirectExchange videoExchange() {
    return new DirectExchange(EXCHANGE, true, false);
  }

  @Bean
  public Queue transcodeQueue() {
    return QueueBuilder.durable(QUEUE_TRANSCODE)
        .deadLetterExchange(DEAD_LETTER_EXCHANGE)
        .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
        .build();
  }

  @Bean
  public Binding transcodeBinding(
      @Qualifier("transcodeQueue") Queue transcodeQueue,
      @Qualifier("videoExchange") DirectExchange videoExchange) {
    return BindingBuilder.bind(transcodeQueue).to(videoExchange).with(ROUTING_KEY);
  }

  @Bean
  public DirectExchange deadLetterExchange() {
    return new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
  }

  @Bean
  public Queue deadLetterQueue() {
    return QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
  }

  @Bean
  public Binding deadLetterBinding(
      @Qualifier("deadLetterQueue") Queue deadLetterQueue,
      @Qualifier("deadLetterExchange") DirectExchange deadLetterExchange) {
    return BindingBuilder.bind(deadLetterQueue)
        .to(deadLetterExchange)
        .with(DEAD_LETTER_ROUTING_KEY);
  }

  @Bean
  public MessageConverter jsonMessageConverter() {
    return new JacksonJsonMessageConverter();
  }
}

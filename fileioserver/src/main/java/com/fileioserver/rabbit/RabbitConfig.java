package com.fileioserver.rabbit;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;

@Configuration
public class RabbitConfig {
  public static final String EXCHANGE = "video_exchange";
  public static final String QUEUE_TRANSCODE = "video_transcode_queue";
  public static final String ROUTING_KEY = "transcode.task";

  @Bean
  public DirectExchange videoExchange() {
    return new DirectExchange(EXCHANGE, true, false);
  }

  @Bean
  public Queue transcodeQueue() {
    return QueueBuilder.durable(QUEUE_TRANSCODE).build();
  }

  @Bean
  public Binding transcodeBinding(Queue transcodeQueue, DirectExchange videoExchange) {
    return BindingBuilder.bind(transcodeQueue).to(videoExchange).with(ROUTING_KEY);
  }

  @Bean
  public MessageConverter jsonMessageConverter() {
    return new JacksonJsonMessageConverter();
  }
}

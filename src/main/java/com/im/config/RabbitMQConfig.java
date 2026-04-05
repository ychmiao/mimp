package com.im.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // 单聊 Direct Exchange
    public static final String DIRECT_EXCHANGE = "im.direct";
    // 单聊队列
    public static final String PRIVATE_QUEUE = "im.private.queue";
    // 单聊 routingKey
    public static final String PRIVATE_ROUTING_KEY = "private";

    // 群聊 Fanout Exchange
    public static final String FANOUT_EXCHANGE = "im.fanout";
    // 群聊队列
    public static final String GROUP_QUEUE = "im.group.queue";

    @Bean
    public DirectExchange directExchange() {
        return new DirectExchange(DIRECT_EXCHANGE);
    }

    @Bean
    public Queue privateQueue() {
        return new Queue(PRIVATE_QUEUE, true);
    }

    @Bean
    public Binding privateBinding() {
        return BindingBuilder.bind(privateQueue())
                .to(directExchange())
                .with(PRIVATE_ROUTING_KEY);
    }

    @Bean
    public FanoutExchange fanoutExchange() {
        return new FanoutExchange(FANOUT_EXCHANGE);
    }

    @Bean
    public Queue groupQueue() {
        return new Queue(GROUP_QUEUE, true);
    }

    @Bean
    public Binding groupBinding() {
        return BindingBuilder.bind(groupQueue()).to(fanoutExchange());
    }
}
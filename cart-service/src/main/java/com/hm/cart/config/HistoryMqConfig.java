package com.hm.cart.config;

import org.springframework.amqp.core.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HistoryMqConfig {

    @Bean("queueHistory")
    public Queue queueHistory(){
        return QueueBuilder.durable("queueHistory").build();
    }

    @Bean("exchangeHistory")
    public DirectExchange exchange(){
        return new DirectExchange("exchangeHistory");
    }

    @Bean
    public Binding bingHistory(@Qualifier("queueHistory") Queue queue,@Qualifier("exchangeHistory") DirectExchange directExchange){
        return BindingBuilder.bind(queue).to(directExchange).with("history");
    }
}

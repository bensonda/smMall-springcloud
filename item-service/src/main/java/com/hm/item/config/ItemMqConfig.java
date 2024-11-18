package com.hm.item.config;

import org.springframework.amqp.core.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ItemMqConfig {
    @Bean("queueItem")
    public Queue queueHistory(){
        return QueueBuilder.durable("queueItem").build();
    }

    @Bean("exchangeItem")
    public DirectExchange exchange(){
        return new DirectExchange("exchangeItem");
    }

    @Bean
    public Binding bingHistory(@Qualifier("queueItem") Queue queue, @Qualifier("exchangeItem") DirectExchange directExchange){
        return BindingBuilder.bind(queue).to(directExchange).with("Item");
    }

}

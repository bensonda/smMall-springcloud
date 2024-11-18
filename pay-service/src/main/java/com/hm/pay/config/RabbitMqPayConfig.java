package com.hm.pay.config;

import org.springframework.amqp.core.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;


@Configuration
public class RabbitMqPayConfig {

    @Bean("payExchange")
    public CustomExchange exchange(){
        Map<String, Object> arguments = new HashMap<>();
        arguments.put("x-delayed-type","direct");
        return new CustomExchange("payExchange","x-delayed-message",true,false,arguments);
    }

    @Bean("payQueue")
    public Queue queue(){
        return QueueBuilder.durable("payQueue").build();
    }

    @Bean
    public Binding bindingPay(@Qualifier("payExchange") CustomExchange customExchange,@Qualifier("payQueue") Queue queue){
        return BindingBuilder.bind(queue).to(customExchange).with("payTTL").noargs();
    }
}

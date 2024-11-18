package com.hm.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;


@SpringBootApplication
public class GatewayApplication{
    public static void main(String[] args) {
//        System.setProperty("reactor.netty.ioWorkerCount","" + Runtime.getRuntime().availableProcessors()*2);
//        System.setProperty("reactor.netty.ioSelectCount", "4");
        SpringApplication.run(GatewayApplication.class,args);
    }

}

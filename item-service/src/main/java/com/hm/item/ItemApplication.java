package com.hm.item;

import com.jd.platform.hotkey.client.ClientStarter;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import javax.annotation.PostConstruct;

@MapperScan("com.hm.item.mapper")
@SpringBootApplication
@EnableScheduling
public class ItemApplication {
    public static void main(String[] args) {
        SpringApplication.run(ItemApplication.class, args);
    }

    @PostConstruct
    public void initHotkey() {
        ClientStarter.Builder builder = new ClientStarter.Builder();
        ClientStarter starter = builder.setAppName("Hot").setEtcdServer("http://192.168.8.3:2379").build();
        starter.startPipeline();
    }
}
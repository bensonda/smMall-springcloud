package com.hm.cart.Listener;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;

@Component
@RequiredArgsConstructor
public class HistoryListener {
    private final MongoTemplate mongoTemplate;

    @RabbitListener(queues ="queueHistory")
    public void saveHistory(String s){
        JSONObject entries = JSONUtil.parseObj(s);
        HashMap map = entries.toBean(HashMap.class);
        System.out.println(map);
        Long cartId = Long.parseLong((String) map.get("ItemId"));
        Long userId = Long.parseLong((String) map.get("Id"));
        LocalDateTime time = LocalDateTime.parse((String)map.get("time"));
        History history = new History(userId,cartId,time);
        mongoTemplate.insert(history);

    }
}

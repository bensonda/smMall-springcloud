package com.hm.pay.Listen;

import com.hm.api.client.ItemClient;
import com.hm.pay.mapper.PayOrderMapper;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PayListener {
    private final PayOrderMapper payOrderMapper;

    private final ItemClient itemClient;

    @RabbitListener(queues = "payQueue")
    @GlobalTransactional
    public void change(Message message){
        String string = new String(message.getBody());
        Long l = Long.valueOf(string);
        try {
            boolean b = payOrderMapper.changePay(l);
            if (b){
                itemClient.reStock(l);
            }
        } catch (Exception e) {
            throw new RuntimeException();
        }
    }
}


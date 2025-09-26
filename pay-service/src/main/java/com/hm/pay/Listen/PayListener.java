package com.hm.pay.Listen;

import com.hm.api.client.ItemClient;
import com.hm.api.client.PayClient;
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

    private final PayClient payClient;

    @RabbitListener(queues = "payQueue")
    @GlobalTransactional(name = "payback")
    public void change(Message message){
        //超时订单也发消息错误
        String string = new String(message.getBody());
        Long l = Long.valueOf(string);
        try {
            boolean b = payOrderMapper.changePay(l);

            Long orderId = payClient.OrderIdByPayId(l);
            if (b){
                itemClient.reStock(orderId);
            }
        } catch (Exception e) {
            throw new RuntimeException();
        }
    }
}


package com.hm.item.Listen;

import cn.hutool.json.JSONUtil;
import com.hm.item.domain.po.Item;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.update.UpdateRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.LinkedBlockingQueue;

@Component
@RequiredArgsConstructor
public class ItemListen {

    LinkedBlockingQueue<Message> items = new LinkedBlockingQueue<>();

    List<Message> midArray = new ArrayList<>();
    LinkedBlockingQueue<Message> completeItems = new LinkedBlockingQueue<>();

    private final RestHighLevelClient highLevelClient;

    private Channel channel;


    @RabbitListener(queues = "queueItem")
    public void updateItem(Message message, Channel channel) throws InterruptedException, IOException {
        items.add(message);
        this.channel=channel;
    }

    @Scheduled(fixedRate = 1000)
    private void updateItemExecutor() throws IOException, InterruptedException {

        if (!items.isEmpty()) {
            BulkRequest bulkRequest = new BulkRequest("hm_item");
            while (!items.isEmpty()) {
                Map<String, Object> itemMap = new HashMap<>();
                Message take = items.take();
                String messageBody = new String(take.getBody());
                Item item = JSONUtil.toBean(messageBody, Item.class);
                UpdateRequest updateRequest = new UpdateRequest();
                if (Objects.nonNull(item.getStatus())) {
                    itemMap.put("status", item.getStatus());
                } else {
                    if (Objects.nonNull(item.getName())) {
                        itemMap.put("name", item.getName());
                    }
                    if (Objects.nonNull(item.getCategory())) {
                        itemMap.put("category", item.getCategory());
                    }
                    if (Objects.nonNull(item.getBrand())) {
                        itemMap.put("brand", item.getBrand());
                    }
                    if (Objects.nonNull(item.getPrice())) {
                        itemMap.put("price", item.getPrice());
                    }
                    if (Objects.nonNull(item.getStock())) {
                        itemMap.put("stock", item.getStock());
                    }
                    if (Objects.nonNull(item.getIsAD())) {
                        itemMap.put("isAD", item.getIsAD());
                    }
                    if (Objects.nonNull(item.getSpec())) {
                        itemMap.put("spec", item.getSpec());
                    }
                    if (Objects.nonNull(item.getImage())) {
                        itemMap.put("image", item.getImage());
                    }
                }
                itemMap.put("update_time", LocalDateTime.now());
                updateRequest.id(String.valueOf(item.getId())).doc(
                        itemMap
                );
                bulkRequest.add(updateRequest);
//                completeItems.add(take);
                midArray.add(take);
            }
            highLevelClient.bulk(bulkRequest, RequestOptions.DEFAULT);
        }
        completeItems.addAll(midArray);
        confirm confirm = new confirm(channel);
        confirm.start();
    }

    class confirm extends Thread{
        private final Channel channel;
        public confirm(Channel channel){
            this.channel=channel;
        }
        @Override
        public void run() {
            while (!completeItems.isEmpty()){
                Message messageComplete = null;
                try {
                    messageComplete = completeItems.take();
                    long deliveryTag = messageComplete.getMessageProperties().getDeliveryTag();
                    this.channel.basicAck(deliveryTag,false);
                } catch (IOException | InterruptedException e) {
                    throw new RuntimeException(e);
                }
//            channel.basicNack(deliveryTag,false,true);
            }
        }
    }
}

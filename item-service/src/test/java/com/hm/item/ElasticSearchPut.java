package com.hm.item;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hm.item.domain.dto.ItemSearchDto;
import com.hm.item.domain.po.Item;
import com.hm.item.service.IItemService;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.client.indices.CreateIndexRequest;
import org.elasticsearch.common.xcontent.XContentType;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@SpringBootTest
@RunWith(SpringRunner.class)
@ActiveProfiles(value = "local")
public class ElasticSearchPut {
    @Autowired
    private RestHighLevelClient restHighLevelClient;
    @Autowired
    private IItemService itemService;
    private String mapping ="{ \n" +
            "  \"settings\": {\n" +
            "    \"analysis\": {\n" +
            "      \"analyzer\": {\n" +
            "        \"text_analyzer\":{\n" +
            "          \"tokenizer\": \"ik_max_word\",\n" +
            "          \"filter\": \"py\"\n" +
            "        },\n" +
            "        \"completion_analyzer\":{\n" +
            "          \"tokenizer\": \"keyword\",\n" +
            "          \"filter\": \"py\"\n" +
            "        }\n" +
            "      },\n" +
            "      \"filter\": {\n" +
            "        \"py\":{\n" +
            "          \"type\":\"pinyin\",\n" +
            "          \"keep_full_pinyin\": false,\n" +
            "          \"keep_joined_full_pinyin\": true,\n" +
            "          \"keep_original\": true,\n" +
            "          \"limit_first_letter_length\": 16,\n" +
            "          \"remove_duplicated_term\": true,\n" +
            "          \"none_chinese_pinyin_tokenize\": false\n" +
            "        }\n" +
            "      }\n" +
            "    }\n" +
            "  }, \n" +
            "  \"mappings\": {\n" +
            "    \"properties\": {\n" +
            "      \"id\":{\n" +
            "        \"type\": \"keyword\"\n" +
            "      },\n" +
            "      \"name\":{\n" +
            "        \"type\": \"text\",\n" +
            "        \"analyzer\": \"text_analyzer\",\n" +
            "        \"search_analyzer\": \"ik_smart\", \n" +
            "        \"copy_to\": \"all\"\n" +
            "      },\n" +
            "      \"price\":{\n" +
            "        \"type\": \"integer\"\n" +
            "      },\n" +
            "      \"stock\":{\n" +
            "        \"type\": \"integer\",\n" +
            "        \"index\": false\n" +
            "      },\n" +
            "      \"image\":{\n" +
            "        \"type\": \"keyword\",\n" +
            "        \"index\": false\n" +
            "      },\n" +
            "      \"category\":{\n" +
            "        \"type\": \"keyword\",\n" +
            "        \"copy_to\": \"all\"\n" +
            "      },\n" +
            "      \"brand\":{\n" +
            "        \"type\": \"keyword\",\n" +
            "        \"copy_to\": \"all\"\n" +
            "      },\n" +
            "      \"spec\":{\n" +
            "        \"type\": \"keyword\",\n" +
            "        \"index\": false\n" +
            "      },\n" +
            "      \"sold\":{\n" +
            "        \"type\": \"integer\"\n" +
            "      },\n" +
            "      \"comment_count\":{\n" +
            "        \"type\": \"integer\",\n" +
            "        \"index\": false\n" +
            "      },\n" +
            "      \"isAD\":{\n" +
            "        \"type\": \"boolean\",\n" +
            "        \"index\": false\n" +
            "      },\n" +
            "      \"status\":{\n" +
            "        \"type\": \"integer\"\n" +
            "      },\n" +
            "      \"create_time\":{\n" +
            "        \"type\": \"date\",\n" +
            "        \"index\": false\n" +
            "      },\n" +
            "      \"update_time\":{\n" +
            "        \"type\": \"date\",\n" +
            "        \"index\": false\n" +
            "      },\n" +
            "      \"creater\":{\n" +
            "        \"type\": \"long\",\n" +
            "        \"index\": false\n" +
            "      },\n" +
            "      \"updater\":{\n" +
            "        \"type\": \"long\",\n" +
            "        \"index\": false\n" +
            "      },\n" +
            "      \"all\":{\n" +
            "        \"type\": \"text\",\n" +
            "        \"analyzer\": \"text_analyzer\",\n" +
            "        \"search_analyzer\": \"ik_smart\"\n" +
            "      },\n" +
            "      \"suggestion\":{\n" +
            "        \"type\": \"completion\",\n" +
            "        \"analyzer\": \"completion_analyzer\",\n" +
            "        \"search_analyzer\": \"ik_smart\"\n" +
            "      }\n" +
            "    }\n" +
            "  }\n" +
            "}";

    @Test
     public void init() throws IOException {
        CreateIndexRequest indexRequest =new CreateIndexRequest("hm_item");
        indexRequest.source(mapping, XContentType.JSON);

        restHighLevelClient.indices().create(indexRequest, RequestOptions.DEFAULT);

    }
    @Test
    public void init2() throws IOException {
        List<Item> items = itemService.list();
        Item item =items.get(0);
        IndexRequest hmItem = new IndexRequest("hm_item").id(String.valueOf(item.getId())).source(JSONUtil.toJsonStr(item),XContentType.JSON);
        restHighLevelClient.index(hmItem,RequestOptions.DEFAULT);
    }
    @Test
    public void init3() throws IOException, InterruptedException {
        List<Item> items = itemService.list();
        int count = items.size();
        AtomicInteger c = new AtomicInteger(1);
        int totalSize = (count/1000) + 1;
        LinkedBlockingQueue<Runnable> linkedBlockingQueue = new LinkedBlockingQueue<>(100);
        ThreadPoolExecutor threadPoolExecutor = new ThreadPoolExecutor(
                13,
                13,
                0,
                TimeUnit.SECONDS,
                linkedBlockingQueue,
                r -> new Thread(r, "elastic" + c.getAndIncrement()),
                new ThreadPoolExecutor.DiscardPolicy()
        );
        CountDownLatch countDownLatch = new CountDownLatch(totalSize);
        for (int i=0;i<=totalSize;i++){
            Page<Item> page = new Page<>(i,1000);
            Page<Item> p = itemService.page(page);
            List<Item> records = p.getRecords();
            TaskThread taskThread = new TaskThread(records, countDownLatch);
            threadPoolExecutor.execute(taskThread);
        }
        countDownLatch.await();
    }
    class TaskThread implements Runnable {

        List<Item> items ;
        CountDownLatch cdl;

        public TaskThread(List<Item> items,CountDownLatch cdl){
            this.items = items;
            this.cdl = cdl;
        }
        @Override
        public void run() {
            BulkRequest bulkRequest = new BulkRequest("hm_item");
            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());
            mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
            for (Item item:items){
                List<String> suggestion = new ArrayList<>();
                suggestion.add(item.getBrand());
                suggestion.add(item.getCategory());
                ItemSearchDto itemSearchDto = BeanUtil.copyProperties(item, ItemSearchDto.class);
                itemSearchDto.setSuggestion(suggestion);
                try {
                    String json= mapper.writeValueAsString(itemSearchDto);
                    bulkRequest.add(new IndexRequest().id(itemSearchDto.getId().toString())
                            .source(json,XContentType.JSON));
                } catch (JsonProcessingException e) {
                    throw new RuntimeException(e);
                }
            }
            try {
                restHighLevelClient.bulk(bulkRequest,RequestOptions.DEFAULT);
                cdl.countDown();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }
}

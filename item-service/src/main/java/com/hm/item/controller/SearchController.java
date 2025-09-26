package com.hm.item.controller;


import cn.hutool.core.lang.TypeReference;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hm.item.domain.dto.ItemDTO;
import com.hm.item.domain.dto.ItemSearchDto;
import com.hm.item.domain.po.History;
import com.hm.item.domain.po.Item;
import com.hm.item.domain.query.ItemPageQuery;
import com.hm.item.service.IItemService;
import com.hmall.common.domain.PageDTO;
import com.hmall.common.utils.BeanUtils;
import com.hmall.common.utils.UserContext;
import com.jd.platform.hotkey.client.callback.JdHotKeyStore;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.MoreLikeThisQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.sort.SortOrder;
import org.elasticsearch.search.suggest.Suggest;
import org.elasticsearch.search.suggest.SuggestBuilder;
import org.elasticsearch.search.suggest.SuggestBuilders;
import org.elasticsearch.search.suggest.completion.CompletionSuggestion;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Api(tags = "搜索相关接口")
@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

    private final IItemService itemService;

    private final RestHighLevelClient highLevelClient;

    private final StringRedisTemplate stringRedisTemplate;

    private final MongoTemplate mongoTemplate;

    AtomicInteger c=new AtomicInteger(1);
    ThreadPoolExecutor threadPoolExecutor = new ThreadPoolExecutor(
            12,
            12,
            0,
            TimeUnit.MINUTES,
            new LinkedBlockingDeque<>(Integer.MAX_VALUE),
            r -> new Thread(r, "hot" + c.getAndIncrement()),
            new ThreadPoolExecutor.AbortPolicy()
    );

    @ApiOperation("搜索商品")
    @GetMapping("/listOrigin")
    public PageDTO<ItemDTO> search(ItemPageQuery query) {

        // 分页查询
        Page<Item> result = itemService.lambdaQuery()
                .like(StrUtil.isNotBlank(query.getKey()), Item::getName, query.getKey())
                .eq(StrUtil.isNotBlank(query.getBrand()), Item::getBrand, query.getBrand())
                .eq(StrUtil.isNotBlank(query.getCategory()), Item::getCategory, query.getCategory())
                .eq(Item::getStatus, 1)
                .between(query.getMaxPrice() != null, Item::getPrice, query.getMinPrice(), query.getMaxPrice())
                .page(query.toMpPage("update_time", false));
        // 封装并返回
        return PageDTO.of(result, ItemDTO.class);

    }
    @GetMapping("/list")
//    @Log
    public PageDTO<ItemDTO> searchByElasticSearch(ItemPageQuery query, @RequestParam Integer pageNo,@RequestParam Integer pageSize,
                                                    @RequestParam(required = false) String sortBy) throws IOException, ExecutionException, InterruptedException {
        Long user = UserContext.getUser();
        getItem getItem = new getItem(query, pageNo, pageSize, sortBy,user);
        Future<PageDTO<ItemDTO>> submit = threadPoolExecutor.submit(getItem);
        return submit.get();

    }
        class getItem implements Callable<PageDTO<ItemDTO>>{
            ItemPageQuery query;
            Integer pageNo;
            Integer pageSize;
            String sortBy;
            Long user;
            public getItem(ItemPageQuery query,Integer pageNo,Integer pageSize,String sortBy,Long user){
                this.query=query;
                this.pageNo=pageNo;
                this.pageSize=pageSize;
                this.sortBy=sortBy;
                this.user=user;
            }
            @Override
            public PageDTO<ItemDTO> call() throws Exception {
                String key = query.getKey();
                String item;
                String searchKey = "item_" + key + query.getCategory() + query.getBrand() + query.getMinPrice() + query.getMaxPrice() + query.getSortBy() + query.getIsAsc() + query.getPageNo() + query.getPageSize();
                if(JdHotKeyStore.isHotKey(searchKey)){
                    Object o = JdHotKeyStore.get(searchKey);
                    if (Objects.nonNull(o)){
                        return (PageDTO<ItemDTO>) o;
                    }else {
                        item = stringRedisTemplate.opsForValue().get(searchKey);
                        if(StrUtil.isNotBlank(item)) {
                            PageDTO<ItemDTO> pageDTO = JSONUtil.toBean(item, new TypeReference<PageDTO<ItemDTO>>() {
                            }, false);
                            JdHotKeyStore.smartSet(searchKey, pageDTO);
                            return pageDTO;
                        }
                    }
                }
                item = stringRedisTemplate.opsForValue().get(searchKey);
                if(StrUtil.isBlank(item)) {

                    SearchRequest request = new SearchRequest("hm_item");
                    BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();
                    //输入模糊查询
                    if (key != null && !key.isEmpty()) {
                        boolQuery.must(QueryBuilders.matchQuery("all", key));
                    } else {
                        boolQuery.must(QueryBuilders.matchAllQuery());
                    }
                    //条件过滤
                    if (query.getBrand() != null && !query.getBrand().isEmpty()) {
                        boolQuery.must(QueryBuilders.matchQuery("all", query.getBrand()));
                    }
                    if (query.getCategory() != null && !query.getCategory().isEmpty()) {
                        boolQuery.must(QueryBuilders.matchQuery("all", query.getCategory()));
                    }
                    boolQuery.filter(QueryBuilders.termQuery("status", 1));
                    if (query.getMaxPrice() != null) {
                        boolQuery.must(QueryBuilders.rangeQuery("price").gte(query.getMinPrice()).lte(query.getMaxPrice()));
                    }
                    if(Objects.nonNull(user)){
                        Query mquery = new Query();
                        mquery.addCriteria(Criteria.where("userId").is(user)).with(Sort.by(Sort.Order.desc("localDateTime"))).limit(10);
                        List<History> histories = mongoTemplate.find(mquery, History.class);
                        int size = histories.size();
                        if (size>0) {
                            MoreLikeThisQueryBuilder.Item[] item1 = new MoreLikeThisQueryBuilder.Item[size];
                            int i =0;
                            for (History history:histories){
                                MoreLikeThisQueryBuilder.Item item2 = new MoreLikeThisQueryBuilder.Item("hm_item", String.valueOf(history.getItemId()));
                                item1[i]=item2;
                                i++;
                            }
                            boolQuery.should(QueryBuilders.moreLikeThisQuery(new String[]{"category","brand"},null,item1)
                                    .minTermFreq(0)
                                    .minDocFreq(1)
                                    .analyzer("ik_smart")
                            );
                        }
                    }
                    request.source().query(boolQuery);
                    request.source().from((pageNo - 1) * pageSize).size(pageSize);
                    if (sortBy != null && !sortBy.isEmpty()) {
                        request.source().sort(sortBy, query.getIsAsc() ? SortOrder.ASC:SortOrder.DESC);
                    }
                    SearchResponse response = highLevelClient.search(request, RequestOptions.DEFAULT);
                    PageDTO<ItemDTO> pageDTO = handleResponse(response);
                    stringRedisTemplate.opsForValue().set(searchKey, JSONUtil.toJsonStr(pageDTO),3, TimeUnit.MINUTES);
                    return pageDTO;
                }
                else {
                    return JSONUtil.toBean(item, new TypeReference<PageDTO<ItemDTO>>() {},false);
                }
            }
        }
        public PageDTO<ItemDTO> handleResponse(SearchResponse response) throws JsonProcessingException {
            SearchHits hits = response.getHits();
            long total = hits.getTotalHits().value;
            long pages;
//            if(total%20==0){
//                pages = (total/20);
//            }else {
//                pages = (total/20)+1;
//            }
            pages=(total-1)/20+1;

            SearchHit[] searchHits = hits.getHits();
            List<ItemDTO> itemDTOS = new ArrayList<>();
            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());
            mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
            for (SearchHit hit:searchHits){
                String sourceAsString = hit.getSourceAsString();
                ItemSearchDto item = mapper.readValue(sourceAsString, ItemSearchDto.class);
                ItemDTO itemDTO = BeanUtils.copyBean(item, ItemDTO.class);
                itemDTO.setSpec(JSONUtil.toBean(itemDTO.getSpec(),String.class));
                itemDTOS.add(itemDTO);
            }
            return new PageDTO<>(total, pages, itemDTOS);
        }

        @GetMapping("/suggestion")
        public List<String> suggestion(@RequestParam String key) throws IOException {
            SearchRequest request = new SearchRequest("hm_item");
            request.source().suggest(new SuggestBuilder().addSuggestion("suggestions",
                    SuggestBuilders.completionSuggestion("suggestion")
                            .prefix(key)
                            .skipDuplicates(true)
                            .size(10)
                    ));
            SearchResponse search = highLevelClient.search(request, RequestOptions.DEFAULT);
            Suggest suggest = search.getSuggest();
            CompletionSuggestion suggestions = suggest.getSuggestion("suggestions");
            List<CompletionSuggestion.Entry.Option> options = suggestions.getOptions();
            List<String> suggestion = new ArrayList<>();
            for (CompletionSuggestion.Entry.Option option:options){
                String op = option.getText().toString();
                suggestion.add(op);
            }
            return suggestion;
        }
}

package com.hm.api.client.fallback;

import com.hm.api.client.ItemClient;
import com.hm.api.domain.dto.ItemDTO;
import com.hm.api.domain.dto.OrderDetailDTO;
import com.hmall.common.utils.CollUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;

import java.util.Collection;
import java.util.List;
@Slf4j
public class ItemClientFallbackFactory implements FallbackFactory<ItemClient> {
    @Override
    public ItemClient create(Throwable cause) {
        return new ItemClient() {
            @Override
            public List<ItemDTO> queryItemByIds(Collection<Long> ids) {
                log.error("查询商品失败",cause);
                return CollUtils.emptyList();
            }

            @Override
            public void deductStock(List<OrderDetailDTO> items) {
                log.error("扣减商品失败",cause);
                throw new RuntimeException(cause);
            }

            @Override
            public void reStock(Long id) {
                log.error("恢复库存失败",cause);
                throw new RuntimeException(cause);
            }

            @Override
            public ItemDTO queryItemById(Long id) {
                log.error("查询商品失败",cause);
                return null;
            }
        };
    }
}

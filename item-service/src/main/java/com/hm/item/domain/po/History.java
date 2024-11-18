package com.hm.item.domain.po;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.time.LocalDateTime;

@CompoundIndex(def = "{'userId':1,'ItemId:1'}")
//@Document(collation = "history")
@Document(collection = "history")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class History implements Serializable {
    @org.springframework.data.annotation.Id
    private String Id;
    private Long userId;
    private Long ItemId;
    private LocalDateTime localDateTime;

    public History(Long userId, Long ItemId, LocalDateTime time) {
        this.userId = userId;
        this.ItemId = ItemId;
        this.localDateTime = time;
    }
}

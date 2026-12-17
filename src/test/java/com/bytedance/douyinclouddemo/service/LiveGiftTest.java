package com.bytedance.douyinclouddemo.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class LiveGiftTest {
    private LiveEventConverter.Item convert(String id, int amount, boolean test) {
        JSONObject event = new JSONObject();
        event.put("gift_value", amount);
        event.put("gift_num", 2);
        event.put("sec_gift_id", id);
        if (id != null) event.put("sec_magic_gift_id", "cube");
        event.put("test", test);
        event.put("msg_id", "sample");
        JSONArray input = new JSONArray();
        input.add(event);
        return LiveEventConverter.convert("live_gift", input).get(0);
    }

    @ParameterizedTest
    @CsvSource({
        "n1/Dg1905sj1FyoBlQBvmbaDZFBNaKuKZH6zxHkv8Lg5x2cRfrKUTb8gzMs=,仙女棒",
        "28rYzVFNyXEXFC8HI+f/WG+I7a6lfl3OyZZjUS+CVuwCgYZrPrUdytGHu0c=,能力药丸",
        "fJs8HKQ0xlPRixn8JAUiL2gFRiLD9S6IFCFdvZODSnhyo9YN8q7xUuVVyZI=,魔法镜",
        "PJ0FFeaDzXUreuUBZH6Hs+b56Jh0tQjrq0bIrrlZmv13GSAL9Q1hf59fjGk=,甜甜圈",
        "IkkadLfz7O/a5UR45p/OOCCG6ewAWVbsuzR/Z+v1v76CBU+mTG/wPjqdpfg=,能量电池",
        "gx7pmjQfhBaDOG2XkWI2peZ66YFWkCWRjZXpTqb23O/epru+sxWyTV/3Ufs=,爱的爆炸",
        "YbLESoUj053FWVYPWUNOAtp4FYnb+/eZbyrLi7ndArVFz14rivgxf0cFrKs=,派对话筒",
        "pGLo7HKNk1i4djkicmJXf6iWEyd+pfPBjbsHmd3WcX0Ierm2UdnRR7UINvI=,神秘空投"
    })
    void cubeUsesDrawnItemEvenWhenValueIsOneCoin(String id, String expected) {
        LiveEventConverter.Item item = convert(id, 10, false);
        assertEquals(expected, item.event.getString("gift"));
        assertEquals(2, item.event.getIntValue("count"));
        assertEquals("sample", item.msgId);
    }

    @Test
    void legacyMessagesKeepUnitPricing() {
        assertEquals("能力药丸", convert(null, 200, false).event.getString("gift"));
        assertEquals("甜甜圈", convert("unknown", 1040, false).event.getString("gift"));
    }

    @Test
    void platformTestsNeverAffectLiveRoomOrConsumeItsDeduplicationKey() {
        LiveEventStore store = new LiveEventStore();
        store.start("room");
        String id = "fJs8HKQ0xlPRixn8JAUiL2gFRiLD9S6IFCFdvZODSnhyo9YN8q7xUuVVyZI=";
        LiveEventConverter.Item sample = convert(id, 10, true);
        String key = "live_gift:" + sample.msgId;
        assertFalse(store.add("room", key, sample.event));
        assertTrue(store.poll("room", 0, 10, false).getJSONArray("events").isEmpty());
        assertNull(store.poll("debug", 0, 10, false));
        assertTrue(store.poll("debug", 0, 10, true).getJSONArray("events").getJSONObject(0).getBooleanValue("test"));
        LiveEventConverter.Item real = convert(id, 10, false);
        assertTrue(store.add("room", key, real.event));
        assertFalse(store.add("room", key, real.event));
        JSONArray events = store.poll("room", 0, 10, false).getJSONArray("events");
        assertEquals(1, events.size());
        assertEquals("魔法镜", events.getJSONObject(0).getString("gift"));
    }
}

package com.hmdp.utils;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.hmdp.dto.Result;
import com.hmdp.entity.Shop;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.yaml.snakeyaml.events.Event;
import org.yaml.snakeyaml.tokens.Token;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

@Component
@Slf4j
public class CacheClient {

    private final RedisTemplate redisTemplate;

    public CacheClient(RedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void set(String key, Object value, Long time, TimeUnit timeUnit) {
        redisTemplate.opsForValue().set(key, value, time, timeUnit);
    }

    public void setWithLogicalExpire(String key, Object value, Long time, TimeUnit timeUnit) {
        //设置逻辑过期
        RedisData redisData = new RedisData();
        redisData.setData(value);
        redisData.setExpireTime(LocalDateTime.now().plusSeconds(timeUnit.toSeconds(time)));
        //写入Redis
        redisTemplate.opsForValue().set(key, redisData);
    }

    public <R,ID> R queryWithPassThrough(String keyPrefix, ID id,
                                Class<R> type, Function<Event.ID, R> dbFallback, Long time, TimeUnit timeUnit) {
        String key = keyPrefix + id;

        //1.从redis查询商铺缓存
        String json = (String) redisTemplate.opsForValue().get(key);

        //2.判断是否存在
        if (StrUtil.isNotBlank(json)) {
            //3.存在，直接返回
            Shop shop = JSONUtil.toBean(json, Shop.class);
            return (R) type;
        }

        //判断命中的是否是空值
        if (json != null) {
            //返回一个错误信息
            return null;

        }

        //4.不存在，根据id查询数据库
        R r = dbFallback.apply((Event.ID) id);

        if (r == null) {
            //将空值写入到redis中
            redisTemplate.opsForValue().set(key, "", RedisConstants.CACHE_NULL_TTL, TimeUnit.MINUTES);
            //5.不存在，返回错误
            return null;
        }

        //6.存在，写入redis
        this.set(key, r, time, timeUnit);
        //7.返回
        return r;
    }
}

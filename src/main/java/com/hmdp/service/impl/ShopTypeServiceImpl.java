package com.hmdp.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.hmdp.dto.Result;
import com.hmdp.entity.Shop;
import com.hmdp.entity.ShopType;
import com.hmdp.mapper.ShopTypeMapper;
import com.hmdp.service.IShopTypeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.utils.RedisConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class ShopTypeServiceImpl extends ServiceImpl<ShopTypeMapper, ShopType> implements IShopTypeService {

    @Autowired
    private RedisTemplate redisTemplate;


    @Override
    public Result queryList() {

        //1.从redis查询商铺类型缓存
        String shopTypeListJson = (String) redisTemplate.opsForValue().get("cache:shop-type:");

        //2.判断是否存在
        if (shopTypeListJson != null && !shopTypeListJson.isEmpty()) {
            //3.存在，直接返回
            List<ShopType> shopTypeList = JSONUtil.toList(shopTypeListJson, ShopType.class);
            return Result.ok(shopTypeList);
        }

        //4.不存在，根据id查询数据库
        List<ShopType> shopTypeList =
                query().orderByAsc("sort").list();
        if (shopTypeList == null) {
            //5.不存在，返回错误
            return Result.fail("店铺不存在");
        }

        //6.存在，写入redis
        redisTemplate.opsForValue().set("cache:shop-type:", JSONUtil.toJsonStr(shopTypeList));
        //7.返回
        return Result.ok(shopTypeList);

    }
}

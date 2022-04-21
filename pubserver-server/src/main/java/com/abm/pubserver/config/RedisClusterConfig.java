package com.abm.pubserver.config;

import com.abm.mediation.config.RedisClusterConfiguration;
import com.abm.mediation.config.RedisShard;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Data
public class RedisClusterConfig {

    private String currentRedisShards;

    private String prevRedisShards;

    public RedisClusterConfiguration getRedisConfiguration() throws Exception {
        RedisClusterConfiguration redisClusterConfiguration = new RedisClusterConfiguration();
        List<RedisShard> currentRedisShards = parseRedisShards(this.currentRedisShards);
        List<RedisShard> prevRedisShards = parseRedisShards(this.prevRedisShards);
        redisClusterConfiguration.setCurrentRedisShards(currentRedisShards);
        redisClusterConfiguration.setPrevRedisShards(prevRedisShards);
        return redisClusterConfiguration;
    }

    private List<RedisShard> parseRedisShards(String strOfShards) throws Exception {
        List<RedisShard> redisShards = new ArrayList<>();

        try {
            String[] shards = strOfShards.split(",");
            for (String shard : shards) {
                String[] shardConfig = shard.split(":");
                RedisShard redisShard = new RedisShard();
                redisShard.setHost(shardConfig[0]);
                redisShard.setPort(Integer.parseInt(shardConfig[1]));
                redisShards.add(redisShard);
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
        return redisShards;
    }
}

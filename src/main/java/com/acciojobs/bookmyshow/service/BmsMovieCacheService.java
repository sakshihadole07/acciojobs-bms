package com.acciojobs.bookmyshow.service;


import com.acciojobs.bookmyshow.model.MovieTypes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class BmsMovieCacheService {

    private static final String KEY ="bms:movie:all";
    private static final Duration TTL = Duration.ofSeconds(60);

    private final StringRedisTemplate redis;
    private final JsonMapper json;
    private final BmsMovieService movie;

    public List<MovieTypes.View> list(){
        try{
            String cached=redis.opsForValue().get(KEY);

            if(cached!=null){
                List<MovieTypes.View> result=json.readValue(cached, new TypeReference<List<MovieTypes.View>>() {
                });
                log.info("MOVIE CATALOG CACHE HIT!");
                return  result;
            }
        }
        catch(DataAccessException | JacksonException ex){
            log.warn("Movie catalogue cache read failed: {}",ex.getClass().getSimpleName());
            return movie.list();
        }
        log.info("MOVIE CATALOG CACHE MISS!");
        List<MovieTypes.View> result=movie.list();
        try{
            redis.opsForValue().set(KEY, json.writeValueAsString(result), TTL);
        }
        catch (DataAccessException | JacksonException ex){
            log.warn("Movie catalogue cache write failure : {}", ex.getClass().getSimpleName());

            return result;
        }

        return result;
    }
}

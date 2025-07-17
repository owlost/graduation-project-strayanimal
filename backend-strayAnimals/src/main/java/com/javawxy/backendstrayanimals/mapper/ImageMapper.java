package com.javawxy.backendstrayanimals.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.javawxy.backendstrayanimals.pojo.Image;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ImageMapper extends BaseMapper<Image> {
    @Select("SELECT * FROM image WHERE image_url = #{url} LIMIT 1")
    Image selectByUrl(String url);
}
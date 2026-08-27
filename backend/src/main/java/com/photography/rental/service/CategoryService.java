package com.photography.rental.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.entity.Category;
import com.photography.rental.mapper.CategoryMapper;
import org.springframework.stereotype.Service;

@Service
public class CategoryService extends ServiceImpl<CategoryMapper, Category> {
}
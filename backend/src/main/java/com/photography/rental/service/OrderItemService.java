package com.photography.rental.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.entity.OrderItem;
import com.photography.rental.mapper.OrderItemMapper;
import org.springframework.stereotype.Service;

@Service
public class OrderItemService extends ServiceImpl<OrderItemMapper, OrderItem> {
}
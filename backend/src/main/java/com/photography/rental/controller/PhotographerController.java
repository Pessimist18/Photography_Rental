package com.photography.rental.controller;

import com.photography.rental.common.Result;
import com.photography.rental.common.BusinessException;
import com.photography.rental.entity.Photographer;
import com.photography.rental.service.PhotographerService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/photographers")
@RequiredArgsConstructor
public class PhotographerController {

    private final PhotographerService photographerService;

    @GetMapping("/list")
    public Result<List<Photographer>> list(@RequestParam(required = false) String keyword) {
        return Result.success(photographerService.listAvailable(keyword));
    }

    @GetMapping("/{id}")
    public Result<Photographer> getById(@PathVariable Long id) {
        Photographer photographer = photographerService.getById(id);
        if (photographer == null) throw new BusinessException(404, "摄影师不存在");
        return Result.success(photographer);
    }
}

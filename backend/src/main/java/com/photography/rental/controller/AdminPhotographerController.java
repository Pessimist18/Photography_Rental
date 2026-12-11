package com.photography.rental.controller;

import com.photography.rental.common.PageResult;
import com.photography.rental.common.Result;
import com.photography.rental.entity.Photographer;
import com.photography.rental.service.PhotographerService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/photographers")
@RequiredArgsConstructor
public class AdminPhotographerController {

    private final PhotographerService photographerService;

    @GetMapping("/list")
    public Result<PageResult<Photographer>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        return Result.success(PageResult.from(photographerService.getAdminPage(keyword, page, size)));
    }

    @PostMapping
    public Result<Photographer> create(@RequestBody Photographer photographer) {
        return Result.success(photographerService.create(photographer));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Photographer photographer) {
        photographerService.update(id, photographer);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        photographerService.delete(id);
        return Result.success();
    }
}

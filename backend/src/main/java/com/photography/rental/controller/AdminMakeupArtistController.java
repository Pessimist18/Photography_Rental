package com.photography.rental.controller;

import com.photography.rental.common.PageResult;
import com.photography.rental.common.Result;
import com.photography.rental.entity.MakeupArtist;
import com.photography.rental.service.MakeupArtistService;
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
@RequestMapping("/api/admin/makeup-artists")
@RequiredArgsConstructor
public class AdminMakeupArtistController {

    private final MakeupArtistService makeupArtistService;

    @GetMapping("/list")
    public Result<PageResult<MakeupArtist>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        return Result.success(PageResult.from(makeupArtistService.getAdminPage(keyword, page, size)));
    }

    @PostMapping
    public Result<MakeupArtist> create(@RequestBody MakeupArtist makeupArtist) {
        return Result.success(makeupArtistService.create(makeupArtist));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody MakeupArtist makeupArtist) {
        makeupArtistService.update(id, makeupArtist);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        makeupArtistService.delete(id);
        return Result.success();
    }
}

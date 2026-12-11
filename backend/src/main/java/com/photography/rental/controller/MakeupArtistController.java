package com.photography.rental.controller;

import com.photography.rental.common.Result;
import com.photography.rental.common.BusinessException;
import com.photography.rental.entity.MakeupArtist;
import com.photography.rental.service.MakeupArtistService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/makeup-artists")
@RequiredArgsConstructor
public class MakeupArtistController {

    private final MakeupArtistService makeupArtistService;

    @GetMapping("/list")
    public Result<List<MakeupArtist>> list(@RequestParam(required = false) String keyword) {
        return Result.success(makeupArtistService.listAvailable(keyword));
    }

    @GetMapping("/{id}")
    public Result<MakeupArtist> getById(@PathVariable Long id) {
        MakeupArtist makeupArtist = makeupArtistService.getById(id);
        if (makeupArtist == null) throw new BusinessException(404, "化妆师不存在");
        return Result.success(makeupArtist);
    }
}

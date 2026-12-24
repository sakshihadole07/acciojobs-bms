package com.acciojobs.bookmyshow.controller;

import com.acciojobs.bookmyshow.model.TheatreType;
import com.acciojobs.bookmyshow.service.BmsTheatreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/bms/theatre")
@RequiredArgsConstructor
public class TheatreApi {
    private final BmsTheatreService service;

    @PostMapping
    public TheatreType.View create(@Valid @RequestBody TheatreType.Input input){
        return service.create(input);
    }
    @GetMapping("/{id}")
    public TheatreType.View get(@PathVariable("id") long id){
        return service.get(id);
    }
}

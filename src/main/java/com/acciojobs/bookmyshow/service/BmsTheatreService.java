package com.acciojobs.bookmyshow.service;

import com.acciojobs.bookmyshow.entity.BmsTheatre;
import com.acciojobs.bookmyshow.exception.BmsMissing;
import com.acciojobs.bookmyshow.model.TheatreType;
import com.acciojobs.bookmyshow.repository.BmsTheatreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BmsTheatreService {
    private final BmsTheatreRepository repository;

    public TheatreType.View create(TheatreType.Input input){
        BmsTheatre theatre=new BmsTheatre(input.name().strip(),input.city().strip());
        return TheatreType.View.from(repository.save(theatre));
    }

    public TheatreType.View get(Long id){
        return TheatreType.View.from(repository.findById(id).orElseThrow(()-> new BmsMissing("Theatre not Missing")));
    }
}

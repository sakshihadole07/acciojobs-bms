package com.acciojobs.bookmyshow.model;

import com.acciojobs.bookmyshow.entity.BmsTheatre;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class TheatreType {
    public record Input(@NotBlank @Size(max=100) String name,
                   @NotBlank @Size(max = 100) String city){

    };
    public record View(Long id,
                       String name,
                       String city){
        public static View from(BmsTheatre bmsTheatre){
            return new View(bmsTheatre.getId(), bmsTheatre.getName(), bmsTheatre.getCity());
        }
    }
}

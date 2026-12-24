package com.acciojobs.bookmyshow.service;

import com.acciojobs.bookmyshow.entity.*;
import com.acciojobs.bookmyshow.enums.SeatTier;
import com.acciojobs.bookmyshow.enums.Status;
import com.acciojobs.bookmyshow.exception.BmsConflict;
import com.acciojobs.bookmyshow.exception.BmsMissing;
import com.acciojobs.bookmyshow.model.ShowTypes;
import com.acciojobs.bookmyshow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ScheduleService {
    private final BmsMovieRepository movies;
    private final BmsTheatreRepository theatres;
    private final BmsTheatreSeatRepository layout;
    private final BmsShowRepository shows;
    private final BmsShowSeatRepository seatInventory;

    public ShowTypes.View schedule(ShowTypes.Input input) {
        BmsMovie movie = movies.findById(input.movieId())
                .orElseThrow(() -> new BmsMissing("Movie is not found"));

        BmsTheatre theatre = theatres.findById(input.theatreId())
                .orElseThrow(() -> new BmsMissing("Theatre not Found"));

        LocalTime start = input.startsAt().toLocalTime();
        if (!List.of(LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                LocalTime.of(18, 0)).contains(start)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "choose a supported start time");
        }
        List<BmsTheatreSeat> seats = layout.findByTheatreIdOrderByLabelAsc(input.theatreId());
        if (seats.isEmpty()) {
            throw new BmsConflict("Initialize the Theatre seats first!");

        }
            BmsShow show = shows.save(new BmsShow(movie, theatre, input.startsAt()));

            for (BmsTheatreSeat seat : seats) {
                int price = seat.getTier() == SeatTier.STANDERD ? input.standardPrice() : input.premiumPrice();

                seatInventory.save(new BmsShowSeat(show, seat, price, Status.AVAILABLE));
            }

         return ShowTypes.View.from(show);
    }
}

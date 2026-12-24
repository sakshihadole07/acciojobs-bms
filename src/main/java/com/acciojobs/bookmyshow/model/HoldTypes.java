package com.acciojobs.bookmyshow.model;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Collection;
import java.util.List;

public class HoldTypes {
    public record input(@NotEmpty @Size(max=8) List<@NotNull @Positive Long> showSeatIds){



    }
    public record seatPrice(long showSeatId, int priceRupees){

    }
    public record View(String ref,
                       Long ShowId,
                       List<seatPrice> showSeatIds,
                       int totalRupees,
                       long expiresAt){

    }
    public record BookingActionView(String ref,
                                    List<Long> showSeatIds,
                                    String state){

    }
    public record CancellationView(String ref,
                                   String state){

    }
    public record BookingListItem(String ref,
                                  long showId,
                                  String state,
                                  long createdAt){

    }
    public record BookingSeatView(long showSeatId,
                                  String label,
                                  int priceRupees){

    }
    public record BookingView(String ref,
                              long showId,
                              String state,
                              long expiresAt,
                              List<BookingSeatView> seats,
                              long totalRupees){

    }
}

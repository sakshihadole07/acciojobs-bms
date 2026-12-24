package com.acciojobs.bookmyshow.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Table(name = "bms_booking_line")
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class HoldLine {
    @EmbeddedId
    private HoldLineId id;

    @Column(nullable = false)
    private int price;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ref", insertable = false, updatable = false)
    private HoldBooking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id", insertable = false, updatable = false)
    private BmsShowSeat showSeat;

    public HoldLine(HoldLineId id, int price){
        this.id=id;
        this.price=price;
    }
}
package com.acciojobs.bookmyshow.entity;

import com.acciojobs.bookmyshow.enums.Status;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "bms_show_seat")
@Getter
@NoArgsConstructor
public class BmsShowSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "show_id", nullable = false)
    private BmsShow show;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "physical_seat_id", nullable = false)
    private BmsTheatreSeat physicalSeat;

    @Column(name = "price_rupees", nullable = false)
    private int priceRupees;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private Status status;

    public BmsShowSeat(BmsShow show, BmsTheatreSeat physicalSeat,
                       int priceRupees, Status status){
        this.show = show;
        this.physicalSeat = physicalSeat;
        this.priceRupees = priceRupees;
        this.status = status;
    }
}
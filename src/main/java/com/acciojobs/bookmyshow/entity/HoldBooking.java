package com.acciojobs.bookmyshow.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="bms_booking")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor

public class HoldBooking {

    @Id
    @Column(length = 36,columnDefinition = "CHAR(36)")
    private String ref;
    @Column(name = "customer_id",nullable = false)
    private long customerId;
    @Column(name = "show_id",nullable = false)
    private long showId;
    @Column(nullable = false, length = 12)
    private String state;
    @Column(name = "expires_at",nullable = false)
    private long expiresAt;
    @Column(name = "created_at",nullable = false)
    private long createdAt;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name="customer_id", insertable = false,updatable = false)
    private BmsCustomer customer;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name="show_id", insertable = false,updatable = false)
    private BmsShow show;

    @OneToMany(mappedBy = "booking")
    private List<HoldLine> lines=new ArrayList<>();

    public HoldBooking(String ref,long customerId,long showId,String state,long expiresAt,long now){
        this.ref=ref;
        this.customerId=customerId;
        this.showId=showId;
        this.state=state;
        this.expiresAt=expiresAt;
        this.createdAt=now;

    }
    public void markConfirmed(){
        state="CONFIRMED";
    }
    public void markCancelled(){
        state="CANCELLED";
    }
}

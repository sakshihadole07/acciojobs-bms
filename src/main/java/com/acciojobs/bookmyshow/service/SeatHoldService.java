package com.acciojobs.bookmyshow.service;

import com.acciojobs.bookmyshow.entity.*;
import com.acciojobs.bookmyshow.exception.BmsConflict;
import com.acciojobs.bookmyshow.exception.BmsMissing;
import com.acciojobs.bookmyshow.model.BookingConfirmed;
import com.acciojobs.bookmyshow.model.HoldTypes;
import com.acciojobs.bookmyshow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class SeatHoldService {

    private final BmsShowSeatRepository seats;
    private final HoldBookingRepository bookings;
    private final HoldingLineRepository lines;
    private final HoldClaimRepository claims;
    private final BmsCustomerRepository customers;
    private final ApplicationEventPublisher publisher;

    public HoldTypes.View hold(long showId, long customerId,HoldTypes.input input){

        if(!customers.existsById(customerId)){
            throw new BmsMissing("Customer not found!");
        }

        // UNIQUE AND SORTED SEATS TO AVOID DATABASE LEVEL DEADLOCKS
        TreeSet<Long> sortedIds = new TreeSet<>(input.showSeatIds());
        if(sortedIds.size() != input.showSeatIds().size()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose unique seats!");
        }

        List<HoldTypes.seatPrice> selected = new ArrayList<>();
        int total = 0;
        for(long seatId : sortedIds){
            BmsShowSeat seat = seats.findForUpdate(showId, seatId)
                    .orElseThrow(() -> new BmsMissing("Show seat not found!"));
            int price = seat.getPriceRupees();
            selected.add(new HoldTypes.seatPrice(seatId, price));
            total+=price;
        }

        // CHECK FOR FUTURE SHOWS FOR GIVEN SHOW ID
        if(bookings.countFutureShows(showId) == 0){
            throw new BmsConflict("This show has started!");
        }

        long now = bookings.currentTimeMillis();
        long expiresAt = now + 300_000L;
        String ref = UUID.randomUUID().toString();

        bookings.saveAndFlush(new HoldBooking(ref, customerId, showId, "HELD", expiresAt, now));

        for(HoldTypes.seatPrice seat : selected){
            long seatId = seat.showSeatId();
            //DELETE EXPIRED CLAIMS FOR GIVEN SEAT
            claims.deleteExpired(seatId, now);

            if(claims.findForUpdate(seatId).isPresent()){
                throw new BmsConflict("Seat is already held or booked!" + seatId);
            }

            lines.save(new HoldLine(new HoldLineId(ref, seatId), seat.priceRupees()));
            claims.save(new HoldClaim(seatId, ref, expiresAt));
        }

        return new HoldTypes.View(ref, showId, selected, total, expiresAt);
    }

    public HoldTypes.BookingActionView confirm(String ref, long customerId){

        List<HoldLine> owned = lockOwnedSeats(ref, customerId);

        List<Long> seatIds = owned.stream().map(line -> line.getShowSeat().getId()).toList();

        HoldBooking booking = bookings.findByRef(ref)
                .orElseThrow(()-> new BmsMissing("Booking not found!"));

        if("CONFIRMED".equals(booking.getState())){
            return new HoldTypes.BookingActionView(ref, seatIds, "CONFIRMED");
        }

        if(!"HELD".equals(booking.getState()) || bookings.countFutureShows(booking.getShowId()) == 0){
            throw new BmsConflict("This booking cannot be confirmed!");
        }

        for(long seatId : seatIds){
            if(claims.confirmActiveClaim(seatId, ref) == 0){
                throw new BmsConflict("One or More seats no longer have an active hold!");
            }
        }

        booking.markConfirmed();

        BmsShow show=owned.getFirst().getShowSeat().getShow();
        BmsCustomer customer=customers.findById(customerId)
                .orElseThrow(()-> new BmsMissing("Customer not found"));


        List<String> labels = owned.stream()
                .map(line -> line.getShowSeat()
                        .getPhysicalSeat()
                        .getLabel())
                .toList();

        int total = owned.stream().mapToInt(HoldLine::getPrice).sum();

        publisher.publishEvent(new BookingConfirmed(
                ref,
                customer.getEmail(),
                show.getMovie().getTitle(),
                show.getTheatre().getName(),
                show.getStartsAt().toString(),
                labels,
                total
        ));



        return new HoldTypes.BookingActionView(ref, seatIds, "CONFIRMED");
    }


    public List<HoldLine> lockOwnedSeats(String ref, long customerId) {

        List<HoldLine> owned =
                lines.findByIdRefAndBookingCustomerIdOrderByIdSeatIdAsc(ref, customerId);

        if (owned.isEmpty()) {
            throw new BmsMissing("Booking not found");
        }

        for (HoldLine line : owned) {

            long seatId = line.getShowSeat().getId();

            long showId = line.getShowSeat().getShow().getId();

            // Correct order: showId first, seatId second
            seats.findForUpdate(showId, seatId)
                    .orElseThrow(() -> new BmsMissing("Show seat not found!"));
        }

        return owned;
    }



    public HoldTypes.CancellationView cancel(String ref, long customerId){
        // REF belong to given CUSTOMER ID
        if(!bookings.existsByRefAndCustomerId(ref, customerId)){
            throw new BmsMissing("Booking does not exist for given customer!");
        }

        //CLAIM SHOULD BE PRESENT BEFORE CONFIRMATION
        List<HoldClaim>claimList=claims.findAllByRef(ref);
        if(claimList.isEmpty()){
            throw new BmsConflict("Claim should be active before booking");
        }

        List<Long>seatIds=new ArrayList<>();
        long showId=claimList.get(0).getShowSeat().getShow().getId();
        //NEEDED TO LOCK THE ROW IN SHOW SEAT FOR OUR SELECTED SEAT
        for(HoldClaim claim:claimList){
            long seatId=claim.getSeatId();
            seatIds.add(seatId);
            seats.findForUpdate(showId,seatId)
                    .orElseThrow(()->new BmsMissing("Booking not found"));
        }

        HoldBooking booking=bookings.findByRef(ref)
                .orElseThrow(()-> new BmsMissing("Booking not found!"));

        if("CANCELLED".equals(booking.getState())){
            return new HoldTypes.CancellationView(ref, "CANCELLED");
        }
        if(!"HELD".equals(booking.getState()) && !"CONFIRMED".equals(booking.getState())){
            throw new BmsConflict("This booking cannot be cancelled!");
        }
        if(bookings.countFutureShows(showId) == 0){
            throw new BmsConflict("This show has already started!");
        }

        for(long seatId:seatIds){
            claims.deleteBySeatIdAndRef(seatId,ref);
        }
        booking.markCancelled();

        return  new HoldTypes.CancellationView(ref, "CANCELLED");
    }

    public List<HoldTypes.BookingListItem> listBookings(long customerId){
        long now = bookings.currentTimeMillis();
        List<HoldTypes.BookingListItem> result = new ArrayList<>();

        for(HoldBooking booking : bookings.findByCustomerIdOrderByCreatedAtDesc(customerId)){
            result.add(new HoldTypes.BookingListItem(
                    booking.getRef(),
                    booking.getShowId(),
                    bookingState(booking, now),
                    booking.getCreatedAt()
            ));
        }

        return  result;
    }

    public HoldTypes.BookingView details(String ref, long customerId){
        // GET BOOKING DETAILS and VALIDATE BOOKING
        HoldBooking booking = bookings.findByRefAndCustomerId(ref, customerId)
                .orElseThrow(() -> new BmsMissing("Booking not found!"));

        // BOOKING STATE USING HELPER METHOD
        String state = bookingState(booking, bookings.currentTimeMillis());

        List<HoldTypes.BookingSeatView> seatViews = new ArrayList<>();
        long total = 0;
        for(HoldLine line : lines.findByIdRefAndBookingCustomerIdOrderByIdSeatIdAsc(ref, customerId)){
            seatViews.add(new HoldTypes.BookingSeatView(
                    line.getShowSeat().getId(),
                    line.getShowSeat().getPhysicalSeat().getLabel(),
                    line.getPrice()
            ));

            total+=line.getPrice();
        }

        return new HoldTypes.BookingView(
                ref,
                booking.getShowId(),
                state,
                booking.getExpiresAt(),
                seatViews,
                total
        );
    }

    private String bookingState(HoldBooking booking, long now){
        if("HELD".equals(booking.getState()) && booking.getExpiresAt() <= now){
            return "EXPIRED";
        }
        return booking.getState();
    }
}
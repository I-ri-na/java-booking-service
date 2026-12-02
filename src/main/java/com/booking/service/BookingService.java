package com.booking.service;

import com.booking.entity.Booking;
import com.booking.jms.AuditMessageFields;
import com.booking.jms.AuditMessageProducer;
import com.booking.repository.BookingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class BookingService {

    @Autowired private BookingRepository bookingRepository;
    @Autowired private AuditMessageProducer auditProducer;

    @Transactional(readOnly = true)
    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Booking getBookingById(Integer id) {
        return bookingRepository.findById(id).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<Booking> getBookingsByClientId(Integer clientId) {
        return bookingRepository.findByClientIdOrderByCheckInAsc(clientId);
    }

    public Booking saveBooking(Booking booking) {
        if (booking.getId() == null) {
            if (booking.getBookedAt() == null) {
                booking.setBookedAt(LocalDateTime.now());
            }
            Booking saved = bookingRepository.saveAndFlush(booking);
            auditProducer.send(AuditMessageFields.TYPE_BOOKING, saved.getId(),
                    AuditMessageFields.ACTION_CREATE, Map.of(), toMap(saved));
            return saved;
        }

        Booking existing = bookingRepository.findById(booking.getId())
                .orElseThrow(() -> new BusinessException("Бронирование не найдено"));
        Map<String, Object> oldValues = toMap(existing);
        existing.setClient(booking.getClient());
        existing.setCheckIn(booking.getCheckIn());
        existing.setCheckOut(booking.getCheckOut());
        existing.setRoomNumber(booking.getRoomNumber());
        existing.setStatus(booking.getStatus());

        Booking saved = bookingRepository.saveAndFlush(existing);
        auditProducer.send(AuditMessageFields.TYPE_BOOKING, saved.getId(),
                AuditMessageFields.ACTION_UPDATE, oldValues, toMap(saved));
        return saved;
    }

    public void deleteBooking(Integer id) {
        Booking booking = bookingRepository.findById(id).orElse(null);
        if (booking == null) {
            return;
        }
        Map<String, Object> oldValues = toMap(booking);
        bookingRepository.delete(booking);
        auditProducer.send(AuditMessageFields.TYPE_BOOKING, id,
                AuditMessageFields.ACTION_DELETE, oldValues, Map.of());
    }

    public static Map<String, Object> toMap(Booking booking) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("clientId", booking.getClient() != null ? booking.getClient().getId() : null);
        values.put("status", booking.getStatus() != null ? booking.getStatus().name() : null);
        values.put("roomNumber", booking.getRoomNumber());
        values.put("checkIn", booking.getCheckIn() != null ? booking.getCheckIn().toString() : null);
        values.put("checkOut", booking.getCheckOut() != null ? booking.getCheckOut().toString() : null);
        return values;
    }
}

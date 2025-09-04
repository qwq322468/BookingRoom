package model;

import enums.ReservationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Reservation {
    private int reservationId;
    private final int userId;
    private final int roomId;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final int attendees;
    private final BigDecimal totalAmount;
    private final ReservationStatus status;
    private LocalDateTime createdAt;

    public Reservation(int userId, int roomId, LocalDateTime startTime, LocalDateTime endTime, int attendees, BigDecimal totalAmount, ReservationStatus status) {
        this.userId = userId;
        this.roomId = roomId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.attendees = attendees;
        this.totalAmount = totalAmount;
        this.status = status;
    }

    public int getReservationId() { return reservationId; }
    public void setReservationId(int reservationId) { this.reservationId = reservationId; }
    public int getUserId() { return userId; }
    public int getRoomId() { return roomId; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public int getAttendees() { return attendees; }
    public ReservationStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public BigDecimal getTotalAmount() { return totalAmount; }

    @Override
    public String toString() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        // 【變更】使用 getCreatedAt() 方法，而非直接存取欄位
        return String.format(
                "Reservation{id=%d, userId=%d, roomId=%d, startTime=%s, attendees=%d, status=%s, amount=%.2f, createdAt=%s}",
                reservationId,
                userId,
                roomId,
                startTime.format(formatter),
                attendees,
                status,
                totalAmount,
                getCreatedAt() != null ? getCreatedAt().format(formatter) : "N/A"
        );
    }
}
package dao;

import model.Reservation;
import enums.ReservationStatus;
import java.time.LocalDateTime;
import java.util.List;

public interface IReservationDAO {
    boolean findConflicts(int roomId, LocalDateTime startTime, LocalDateTime endTime);
    List<Reservation> findPendingByTime(int roomId, LocalDateTime startTime, LocalDateTime endTime);
    boolean updateStatus(int reservationId, ReservationStatus newStatus);
    Reservation save(Reservation reservation);
}

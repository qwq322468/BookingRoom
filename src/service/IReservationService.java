package service;

import model.Reservation;
import java.time.LocalDateTime;

public interface IReservationService {
    Reservation createReservation(int userId, int roomId, LocalDateTime startTime,
                                  int attendees, boolean isPaid) throws Exception;
}

package dao;

import model.MeetingRoom;
import model.Reservation;
import java.util.List;

public interface IMeetingRoomDAO {
    MeetingRoom findById(int roomId);
    MeetingRoom save(MeetingRoom room);
    List<Reservation> findAllReservations();
}
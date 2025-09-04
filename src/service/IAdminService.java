package service;

import model.Equipment;
import model.MeetingRoom;
import model.Reservation;

import enums.Role;

import java.io.IOException;
import java.util.List;

public interface IAdminService {
    MeetingRoom addRoom(MeetingRoom room, int adminUserId) throws Exception;
    List<Reservation> getAllReservations();
    void exportReservationsAsCSV() throws IOException;
    void sendNotification(int userId, String message);
    Equipment addEquipment(String name, int adminUserId) throws Exception;
    void assignEquipmentToRoom(int roomId, int equipmentId, int adminUserId) throws Exception;
    void updateUserRole(int targetUserId, Role newRole, int adminUserId) throws Exception;
}

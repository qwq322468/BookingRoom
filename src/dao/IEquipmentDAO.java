package dao;

import model.Equipment;

import java.util.List;

public interface IEquipmentDAO {
    Equipment save(Equipment equipment);
    void assignToRoom(int roomId, int equipmentId);
    List<Equipment> findByRoomId(int roomId);
}
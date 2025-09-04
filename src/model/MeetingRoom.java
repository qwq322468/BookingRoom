package model;

import java.time.LocalTime;
import java.util.List;
import java.util.ArrayList;

public class MeetingRoom {
    private int roomId;
    private final String name;
    private final int capacity;
    private final LocalTime availableStartTime;
    private final LocalTime availableEndTime;
    private List<Equipment> equipmentList = new ArrayList<>();

    public MeetingRoom(String name, int capacity, LocalTime availableStartTime, LocalTime availableEndTime) {
        this.name = name;
        this.capacity = capacity;
        this.availableStartTime = availableStartTime;
        this.availableEndTime = availableEndTime;
    }
    public int getRoomId() { return roomId; }
    public void setRoomId(int roomId) { this.roomId = roomId; }
    public String getName() { return name; }
    public int getCapacity() { return capacity; }
    public LocalTime getAvailableStartTime() { return availableStartTime; }
    public LocalTime getAvailableEndTime() { return availableEndTime; }
    public List<Equipment> getEquipmentList() { return equipmentList; }
    public void setEquipmentList(List<Equipment> equipmentList) { this.equipmentList = equipmentList; }
}

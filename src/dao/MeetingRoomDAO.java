package dao;

import model.MeetingRoom;
import model.Reservation;
import enums.ReservationStatus;
import util.DatabaseUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MeetingRoomDAO implements IMeetingRoomDAO {
    private static final Logger logger = Logger.getLogger(MeetingRoomDAO.class.getName());
    private final IEquipmentDAO equipmentDAO;

    public MeetingRoomDAO(IEquipmentDAO equipmentDAO) {
        this.equipmentDAO = equipmentDAO;
    }

    // 查詢指定 roomId 的會議室資訊
    @Override
    public MeetingRoom findById(int roomId) {
        String sql = "SELECT * FROM meeting_rooms WHERE room_id = ?";
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) { // 建立預備語句
            // 將 roomId 傳入 SQL 的 ? 參數
            pstmt.setInt(1, roomId);
            ResultSet rs = pstmt.executeQuery(); // 執行查詢
            if (rs.next()) { // 建立 MeetingRoom 物件，並從結果集中讀取欄位資料
                MeetingRoom room = new MeetingRoom(
                        rs.getString("name"),
                        rs.getInt("capacity"),
                        rs.getTime("available_start_time").toLocalTime(),// java.sql.Time → java.time.LocalTime
                        rs.getTime("available_end_time").toLocalTime()
                );
                room.setRoomId(rs.getInt("room_id"));// 設定主鍵
                room.setEquipmentList(equipmentDAO.findByRoomId(roomId));// 查詢該會議室的設備列表：使用注入的 equipmentDAO
                return room;
            }
        } catch (SQLException e) {
            // 記錄錯誤日誌
            logger.log(Level.SEVERE, "查詢會議室失敗，ID: " + roomId, e);
        }
        return null; // 若查無資料或發生例外，回傳 null
    }

    @Override
    public MeetingRoom save(MeetingRoom room) {
        // 將會議室資料寫入資料庫
        String sql = "INSERT INTO meeting_rooms (name, capacity, available_start_time, available_end_time) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseUtil.getConnection();
             // 將資料設入 SQL 的 ? 占位符中
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, room.getName());
            pstmt.setInt(2, room.getCapacity());
            pstmt.setTime(3, Time.valueOf(room.getAvailableStartTime()));// LocalTime → java.sql.Time
            pstmt.setTime(4, Time.valueOf(room.getAvailableEndTime()));
            int affectedRows = pstmt.executeUpdate();// 執行 INSERT 並取得影響行數
            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        room.setRoomId(rs.getInt(1)); // 設定自動生成的 roomId
                        return room;
                    }
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "儲存會議室失敗: " + room.getName(), e);
        }
        return null;
    }

    @Override
    public List<Reservation> findAllReservations() {
        List<Reservation> reservations = new ArrayList<>();// 建立結果集合
        String sql = "SELECT * FROM reservations ORDER BY start_time";
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);// 預備語句
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                // 將查詢結果轉換成 Reservation 物件
                Reservation res = new Reservation(
                        rs.getInt("user_id"),
                        rs.getInt("room_id"),
                        rs.getTimestamp("start_time").toLocalDateTime(),// Timestamp → LocalDateTime
                        rs.getTimestamp("end_time").toLocalDateTime(),
                        rs.getInt("attendees"),
                        rs.getBigDecimal("total_amount"),
                        ReservationStatus.valueOf(rs.getString("status")) // 將字串轉換為 enum
                );
                res.setReservationId(rs.getInt("reservation_id"));
                res.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                reservations.add(res);// 加入結果清單
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "查詢所有預約紀錄時失敗", e);
        }
        return reservations; // 回傳查詢結果
    }
}
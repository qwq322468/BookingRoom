package dao;

import model.Equipment;
import util.DatabaseUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

//負責處理設備的資料庫操作
public class EquipmentDAO implements IEquipmentDAO {
    private static final Logger logger = Logger.getLogger(EquipmentDAO.class.getName());

    @Override
    //將新設備資料寫入 equipment 資料表
    public Equipment save(Equipment equipment) {
        String sql = "INSERT INTO equipment (name) VALUES (?)";
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, equipment.getName());
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) { // 取得自動生成的 equipment_id
                    if (rs.next()) {
                        equipment.setEquipmentId(rs.getInt(1));
                        return equipment;
                    }
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "儲存設備失敗: " + equipment.getName(), e);
        }
        return null;
    }

    @Override
    //將equipmentId指派給roomId
    public void assignToRoom(int roomId, int equipmentId) {
        String sql = "INSERT INTO room_equipment (room_id, equipment_id) VALUES (?, ?)";
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, roomId);
            pstmt.setInt(2, equipmentId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            if (!e.getSQLState().equals("23000")) {
                logger.log(Level.SEVERE, String.format("指派設備(ID:%d)至會議室(ID:%d)失敗", equipmentId, roomId), e);
            }
        }
    }

    @Override
    //查詢會議室擁有的所有設備
    public List<Equipment> findByRoomId(int roomId) {
        List<Equipment> equipmentList = new ArrayList<>();
        //回傳的設備資訊封裝成 Equipment 物件並加入 List 回傳
        String sql = "SELECT e.* FROM equipment e " +
                "JOIN room_equipment re ON e.equipment_id = re.equipment_id " +
                "WHERE re.room_id = ?";
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, roomId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Equipment equipment = new Equipment(rs.getString("name"));
                    equipment.setEquipmentId(rs.getInt("equipment_id"));
                    equipmentList.add(equipment);
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "查詢會議室設備失敗, 會議室ID: " + roomId, e);
        }
        return equipmentList;
    }
}
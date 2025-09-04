package dao;

import model.Reservation;
import enums.ReservationStatus;
import util.DatabaseUtil;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ReservationDAO implements IReservationDAO {
    private static final Logger logger = Logger.getLogger(ReservationDAO.class.getName());

    @Override
    //檢查是否存在與某個時間區段衝突的 已確認 CONFIRMED 預約
    public boolean findConflicts(int roomId, LocalDateTime startTime, LocalDateTime endTime) {
        String sql = "SELECT COUNT(*) FROM reservations WHERE room_id = ? AND status = 'CONFIRMED' AND start_time < ? AND end_time > ?";
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, roomId);
            pstmt.setTimestamp(2, Timestamp.valueOf(endTime));
            pstmt.setTimestamp(3, Timestamp.valueOf(startTime));
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) { return rs.getInt(1) > 0; }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "查詢預約衝突時失敗，會議室ID: " + roomId, e);
        }
        return false;
    }

    @Override
    //找出與指定時間區段重疊的 暫存（PENDING） 預約，用來處理尚未付款、待確認的預約清單
    public List<Reservation> findPendingByTime(int roomId, LocalDateTime startTime, LocalDateTime endTime) {
        List<Reservation> pendingReservations = new ArrayList<>();
        String sql = "SELECT * FROM reservations WHERE room_id = ? AND status = 'PENDING' AND start_time < ? AND end_time > ?";
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, roomId);
            pstmt.setTimestamp(2, Timestamp.valueOf(endTime));
            pstmt.setTimestamp(3, Timestamp.valueOf(startTime));
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Reservation res = new Reservation(
                            rs.getInt("user_id"),
                            rs.getInt("room_id"),
                            rs.getTimestamp("start_time").toLocalDateTime(),
                            rs.getTimestamp("end_time").toLocalDateTime(),
                            rs.getInt("attendees"),
                            rs.getBigDecimal("total_amount"),
                            ReservationStatus.valueOf(rs.getString("status"))
                    );
                    res.setReservationId(rs.getInt("reservation_id"));
                    res.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    pendingReservations.add(res);
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "查詢暫存預約時失敗，會議室ID: " + roomId, e);
        }
        return pendingReservations;
    }

    @Override
    //更新預約狀態
    public boolean updateStatus(int reservationId, ReservationStatus newStatus) {
        String sql = "UPDATE reservations SET status = ? WHERE reservation_id = ?";
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, newStatus.name());//將 Enum 轉為字串
            pstmt.setInt(2, reservationId);
            return pstmt.executeUpdate() > 0; //代表有更新
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "更新預約狀態失敗，ID: " + reservationId, e);
        }
        return false; //更新失敗或異常
    }

    @Override
    //將新預約寫入 reservations 資料表
    public Reservation save(Reservation reservation) {
        String sql = "INSERT INTO reservations (user_id, room_id, start_time, end_time, attendees, total_amount, status) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) { //取德系統產生的 reservation_id
            pstmt.setInt(1, reservation.getUserId());
            pstmt.setInt(2, reservation.getRoomId());
            pstmt.setTimestamp(3, Timestamp.valueOf(reservation.getStartTime()));//LocalDateTime 轉為 Timestamp 存入 DB
            pstmt.setTimestamp(4, Timestamp.valueOf(reservation.getEndTime()));
            pstmt.setInt(5, reservation.getAttendees());
            pstmt.setBigDecimal(6, reservation.getTotalAmount());
            pstmt.setString(7, reservation.getStatus().name());

            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        reservation.setReservationId(rs.getInt(1));
                        return reservation;
                    }
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "儲存預約失敗: " + reservation, e);
        }
        return null;
    }
}
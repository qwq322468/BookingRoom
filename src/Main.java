import dao.*;
import enums.*;
import model.*;
import service.*;
import util.DatabaseUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;



public class Main {
    //記錄這個類別中的事件與錯誤，方便除錯與追蹤系統運作狀況。
    private static final Logger logger = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        System.out.println("--- 會議室預約系統 CLI 演示 (最終優化版) ---");
        // 測試資料庫連線，確保環境正常。
        DatabaseUtil.testConnection();

        // === 初始化 DAO 與 Service ===
        IUserDAO userDAO = new UserDAO();
        IReservationDAO reservationDAO = new ReservationDAO();
        IEquipmentDAO equipmentDAO = new EquipmentDAO();
        IMeetingRoomDAO meetingRoomDAO = new MeetingRoomDAO(equipmentDAO);

        IAuthService authService = new AuthService(userDAO);
        IAdminService adminService = new AdminService(meetingRoomDAO, userDAO, equipmentDAO);
        IReservationService reservationService = new ReservationService(reservationDAO, meetingRoomDAO, adminService);

        MeetingRoom savedRoom;
        User userA, userB, userC, admin;

        // === 準備階段：清空資料庫並建立測試用戶 ===
        try {
            System.out.println("\n[準備階段] 清理資料庫並註冊使用者...");
            Object[] users = setupInitialData(authService, userDAO);
            userA = (User) users[0];
            userB = (User) users[1];
            userC = (User) users[2];
            admin = (User) users[3];

            // 管理員新增會議室
            System.out.println("\n[準備階段] 系統管理員 (ID=" + admin.getUserId() + ") 新增一間會議室...");
            MeetingRoom roomToAdd = new MeetingRoom("R101", 10, LocalTime.of(9, 0), LocalTime.of(18, 0));
            // 呼叫管理員服務來新增會議室，並檢查回傳值確認操作成功。
            savedRoom = adminService.addRoom(roomToAdd, admin.getUserId());
            if (savedRoom == null) {
                throw new Exception("新增會議室失敗，未能從資料庫取回物件。");
            }
            System.out.println("成功新增會議室: " + savedRoom.getName() + " (ID=" + savedRoom.getRoomId() + ")");

            // 管理員新增設備並指派給會議室
            System.out.println("\n[準備階段] 管理員新增設備並指派給會議室...");
            Equipment projector = adminService.addEquipment("投影機", admin.getUserId());
            Equipment whiteboard = adminService.addEquipment("白板", admin.getUserId());
            adminService.assignEquipmentToRoom(savedRoom.getRoomId(), projector.getEquipmentId(), admin.getUserId());
            adminService.assignEquipmentToRoom(savedRoom.getRoomId(), whiteboard.getEquipmentId(), admin.getUserId());
            System.out.println("成功指派設備至會議室 " + savedRoom.getName());

        } catch (Exception e) {
            // 如果在準備階段發生任何錯誤，記錄嚴重等級的日誌並終止
            logger.log(Level.SEVERE, "準備階段失敗", e);
            return;
        }

        // 定義一個所有情境都會用到的預約時間點，方便測試。
        LocalDateTime reservationTime = LocalDateTime.now().plusDays(1).withHour(14).withMinute(0).withSecond(0).withNano(0);

        // === 業務邏輯情境模擬 ===

        // 情境1：使用者A預約明天14:00，未付款
        System.out.println("\n[情境 1] 使用者 A (ID=" + userA.getUserId() + ") 預約明天 " + reservationTime.toLocalTime() + "，未付款...");
        try {
            Reservation pendingReservation = reservationService.createReservation(userA.getUserId(), savedRoom.getRoomId(), reservationTime, 5, false);
            if (pendingReservation != null) {
                System.out.println("✅ 成功建立暫存預約：" + pendingReservation);
            }
        } catch (Exception e) {
            System.err.println("❌ 預約失敗: " + e.getMessage());
        }

        // 情境2：使用者B預約同一時段，已付款，會自動取消A的暫存預約
        System.out.println("\n[情境 2] 使用者 B (ID=" + userB.getUserId() + ") 預約明天 " + reservationTime.toLocalTime() + "，已付款...");
        try {
            Reservation confirmedReservation = reservationService.createReservation(userB.getUserId(), savedRoom.getRoomId(), reservationTime, 8, true);
            if (confirmedReservation != null) {
                System.out.println("✅ 成功建立已確認預約：" + confirmedReservation);
            }
        } catch (Exception e) {
            System.err.println("❌ 預約失敗: " + e.getMessage());
        }

        // 情境3：使用者C嘗試預約已被CONFIRMED的時段，會失敗
        System.out.println("\n[情境 3] 使用者 C (ID=" + userC.getUserId() + ") 嘗試預約明天 " + reservationTime.toLocalTime() + "...");
        try {
            reservationService.createReservation(userC.getUserId(), savedRoom.getRoomId(), reservationTime, 4, false);
        } catch (Exception e) {
            System.err.println("✅ 預約失敗: " + e.getMessage());
        }

        // 情境3.5：管理員查詢所有預約紀錄
        System.out.println("\n[情境 3.5] 管理員預覽所有預約紀錄...");
        try {
            List<Reservation> allReservations = adminService.getAllReservations();
            if (allReservations.isEmpty()) {
                System.out.println("    目前沒有任何預約紀錄。");
            } else {
                System.out.println("    找到 " + allReservations.size() + " 筆預約紀錄:");
                for (Reservation res : allReservations) {
                    System.out.println("    -> " + res);
                }
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "預覽所有預約時發生錯誤", e);
        }

        // 情境4：管理員將使用者C升級為管理員
        System.out.println("\n[情境 4] 系統管理員 (ID=" + admin.getUserId() + ") 將使用者 C (ID=" + userC.getUserId() + ") 提升為管理員...");
        try {
            adminService.updateUserRole(userC.getUserId(), Role.ADMIN, admin.getUserId());
            User updatedUserC = userDAO.findById(userC.getUserId());
            System.out.println("✅ 成功更新使用者角色: " + updatedUserC.getName() + " 現在的角色是 " + updatedUserC.getRole());
        } catch (Exception e) {
            logger.log(Level.SEVERE, "更新使用者角色時發生錯誤", e);
        }

        // 情境5：查詢會議室（含設備）
        System.out.println("\n[情境 5] 檢視會議室詳細資訊...");
        MeetingRoom detailedRoom = meetingRoomDAO.findById(savedRoom.getRoomId());
        if (detailedRoom != null) {
            System.out.println("    會議室: " + detailedRoom.getName());
            System.out.println("    容量: " + detailedRoom.getCapacity());
            System.out.println("    可用設備: " + detailedRoom.getEquipmentList());
        }

        // 情境6：管理員匯出所有預約紀錄
        System.out.println("\n[情境 6] 管理員匯出所有預約紀錄...");
        try {
            adminService.exportReservationsAsCSV();
            System.out.println("✅ 報表已成功匯出至 reservations_export.csv");
        } catch(Exception e) {
            logger.log(Level.SEVERE, "匯出 CSV 報表時發生錯誤", e);
        }
    }

    // 初始化資料庫，清空舊資料，並建立測試用的使用者。
    private static Object[] setupInitialData(IAuthService authService, IUserDAO userDAO) throws Exception {
        System.out.println("    正在初始化資料庫...");
        try (Connection conn = DatabaseUtil.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("SET FOREIGN_KEY_CHECKS = 0;");
            stmt.execute("TRUNCATE TABLE reservations;");
            stmt.execute("TRUNCATE TABLE room_equipment;");
            stmt.execute("TRUNCATE TABLE meeting_rooms;");
            stmt.execute("TRUNCATE TABLE users;");
            stmt.execute("TRUNCATE TABLE equipment;");
            stmt.execute("SET FOREIGN_KEY_CHECKS = 1;");
            System.out.println("    資料庫清理完畢。");
        } catch (Exception e) {
            logger.log(Level.SEVERE, "清理資料庫時發生錯誤", e);
            throw e;
        }

        System.out.println("    正在註冊模擬使用者...");
        User userA = authService.registerLocalUser("使用者A", "userA@example.com", "0912345678", "password123");
        User userB = authService.registerSocialUser("使用者B", "userB@example.com", "google", "google-user-id-b");
        User userC = authService.registerLocalUser("使用者C", "userC@example.com", null, "password789");
        User admin = authService.registerLocalUser("系統管理員", "admin@example.com", null, "adminpass");

        // 模擬系統初次部署時，直接在資料庫中設定第一位管理員。
        System.out.println("    正在拔擢第一位系統管理員 (ID=" + admin.getUserId() + ")...");
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("UPDATE users SET role = 'ADMIN' WHERE user_id = ?")) {
            pstmt.setInt(1, admin.getUserId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "拔擢第一位管理員時失敗", e);
            throw e;
        }
        // 重新從資料庫獲取已更新角色的管理員物件，確保記憶體中的資料與資料庫同步。
        admin = userDAO.findById(admin.getUserId());

        if (admin != null && admin.getCreatedAt() != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            System.out.println("    管理員 " + admin.getName() + " 的帳號建立時間: " + admin.getCreatedAt().format(formatter));
        }

        System.out.println("    使用者註冊與設定完畢。");
        return new Object[]{userA, userB, userC, admin};
    }
}
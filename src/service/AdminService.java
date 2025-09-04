package service;

import dao.IEquipmentDAO;
import dao.IMeetingRoomDAO;
import dao.IUserDAO;
import model.Equipment;
import model.MeetingRoom;
import model.Reservation;
import model.User;
import enums.Role;

import java.io.FileWriter;
import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AdminService implements IAdminService {
    private final IMeetingRoomDAO meetingRoomDAO;
    private final IUserDAO userDAO;
    private final IEquipmentDAO equipmentDAO;
    private static final Logger logger = Logger.getLogger(AdminService.class.getName());

    public AdminService(IMeetingRoomDAO meetingRoomDAO, IUserDAO userDAO, IEquipmentDAO equipmentDAO) {
        this.meetingRoomDAO = meetingRoomDAO;
        this.userDAO = userDAO;
        this.equipmentDAO = equipmentDAO;
    }

    @Override
    //管理員新增會議室，通過驗證才呼叫 DAO 儲存
    public MeetingRoom addRoom(MeetingRoom room, int adminUserId) throws Exception {
        User admin = userDAO.findById(adminUserId);
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new Exception("權限不足：只有系統管理員可以新增會議室。");
        }
        logger.log(Level.INFO, "管理員 {0} ({1}) 正在新增會議室: {2}", new Object[]{admin.getName(), adminUserId, room.getName()});
        return meetingRoomDAO.save(room);
    }

    @Override
    //取得所有會議室預約記錄
    public List<Reservation> getAllReservations() {
        return meetingRoomDAO.findAllReservations();
    }

    @Override
    //將預約紀錄匯出為 CSV 檔案
    public void exportReservationsAsCSV() throws IOException {
        logger.info("開始匯出預約紀錄至 CSV...");
        List<Reservation> reservations = getAllReservations();
        if (reservations.isEmpty()) {
            logger.info("沒有預約紀錄可供匯出。");
            return;
        }
        try (FileWriter writer = new FileWriter("reservations_export.csv")) {
            writer.append("ReservationID,UserID,RoomID,StartTime,EndTime,Attendees,Status\n");
            for (Reservation res : reservations) {
                writer.append(String.valueOf(res.getReservationId())).append(",");
                writer.append(String.valueOf(res.getUserId())).append(",");
                writer.append(String.valueOf(res.getRoomId())).append(",");
                writer.append(res.getStartTime().toString()).append(",");
                writer.append(res.getEndTime().toString()).append(",");
                writer.append(String.valueOf(res.getAttendees())).append(",");
                writer.append(res.getStatus().name()).append("\n");
            }
        }
        logger.log(Level.INFO, "成功匯出 {0} 筆預約紀錄。", reservations.size());
    }

    @Override
    // 發送通知給使用者
    public void sendNotification(int userId, String message) {
        User user = userDAO.findById(userId);
        if (user != null) {
            logger.log(Level.INFO, "正在準備發送通知給使用者 {0} ({1})", new Object[]{user.getName(), userId});
            if (user.getPhone() != null && !user.getPhone().isEmpty()) {
                System.out.printf("    [通知] 正在發送簡訊至 %s (%s): %s%n", user.getName(), user.getPhone(), message);
            } else {
                System.out.printf("    [通知] 正在發送系統訊息給 %s: %s%n", user.getName(), message);
            }
        } else {
            logger.log(Level.WARNING, "嘗試發送通知失敗：找不到使用者 ID {0}", userId);
        }
    }

    @Override
    //管理員新增設備
    public Equipment addEquipment(String name, int adminUserId) throws Exception {
        User admin = userDAO.findById(adminUserId);
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new Exception("權限不足：只有系統管理員可以新增設備。");
        }
        logger.log(Level.INFO, "管理員 {0} 正在新增設備: {1}", new Object[]{admin.getName(), name});
        return equipmentDAO.save(new Equipment(name));
    }

    @Override
    //管理員指派設備給會議室
    public void assignEquipmentToRoom(int roomId, int equipmentId, int adminUserId) throws Exception {
        User admin = userDAO.findById(adminUserId);
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new Exception("權限不足：只有系統管理員可以指派設備。");
        }
        logger.log(Level.INFO, "管理員 {0} 正在指派設備(ID:{1})至會議室(ID:{2})", new Object[]{admin.getName(), equipmentId, roomId});
        equipmentDAO.assignToRoom(roomId, equipmentId);
    }

    @Override
    //管理員調整某使用者的權限角色
    public void updateUserRole(int targetUserId, Role newRole, int adminUserId) throws Exception {
        User admin = userDAO.findById(adminUserId);
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new Exception("權限不足：只有系統管理員可以更新使用者角色。");
        }
        logger.log(Level.INFO, "管理員 {0} 正在將使用者(ID:{1})的角色更新為 {2}", new Object[]{admin.getName(), targetUserId, newRole});
        if (!userDAO.updateUserRole(targetUserId, newRole)) {
            throw new Exception("更新使用者角色失敗。");
        }
    }
}
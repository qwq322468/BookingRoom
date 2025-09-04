package service;

import dao.IMeetingRoomDAO;
import dao.IReservationDAO;
import model.MeetingRoom;
import model.Reservation;
import enums.ReservationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ReservationService implements IReservationService {
    private final IReservationDAO reservationDAO;
    private final IMeetingRoomDAO meetingRoomDAO;
    private final IAdminService adminService;
    private static final Logger logger = Logger.getLogger(ReservationService.class.getName());

    public ReservationService(IReservationDAO rDAO, IMeetingRoomDAO mDAO, IAdminService aService) {
        this.reservationDAO = rDAO;
        this.meetingRoomDAO = mDAO;
        this.adminService = aService;
    }

    @Override
    //建立新的會議室預約並根據是否已付款決定狀態為 CONFIRMED 或 PENDING。已付款還需取消相同時段的暫存預約並通知其他人
    public Reservation createReservation(int userId, int roomId, LocalDateTime startTime, int attendees, boolean isPaid) throws Exception {
        LocalDateTime endTime = startTime.plusHours(1);
        MeetingRoom room = meetingRoomDAO.findById(roomId);
        //錯誤檢查
        if (room == null) {
            throw new Exception("會議室不存在: " + roomId);
        }
        if (attendees > room.getCapacity()) {
            throw new Exception("參與人數 " + attendees + " 已超過會議室容量 " + room.getCapacity());
        }
        if (startTime.getMinute() != 0 || startTime.getSecond() != 0) {
            throw new Exception("預約時間必須為整點。");
        }
        if (startTime.toLocalTime().isBefore(room.getAvailableStartTime()) || endTime.toLocalTime().isAfter(room.getAvailableEndTime())) {
            throw new Exception("預約時間不在會議室的開放時段內。");
        }
        if (startTime.isBefore(LocalDateTime.now())) {
            throw new Exception("不能預約過去的時間。");
        }

        if (reservationDAO.findConflicts(roomId, startTime, endTime)) {
            throw new Exception("預約衝突：該時段已被確認預約。");
        }

        Reservation newReservation;
        if (isPaid) { //已付款優先並通知其他預約取消
            System.out.println("已付款預約，正在處理相同時段的暫存預約...");
            List<Reservation> pendingToCancel = reservationDAO.findPendingByTime(roomId, startTime, endTime);
            for (Reservation res : pendingToCancel) {
                boolean success = reservationDAO.updateStatus(res.getReservationId(), ReservationStatus.CANCELLED);
                if (success) {
                    String message = String.format("您於 %s 的暫存預約已被更高優先權的預約取代，系統已自動為您取消。", res.getStartTime());
                    adminService.sendNotification(res.getUserId(), message);
                } else {
                    logger.log(Level.WARNING, "嘗試取消預約失敗，預約ID: {0}", res.getReservationId());
                }
            }
            System.out.printf("已成功取消 %d 筆暫存預約並發送通知。%n", pendingToCancel.size());
            newReservation = new Reservation(userId, roomId, startTime, endTime, attendees, BigDecimal.valueOf(attendees * 100L), ReservationStatus.CONFIRMED);
        } else { //未付款的預約狀態設為「PENDING」
            System.out.println("未付款預約，狀態設為暫存。");
            newReservation = new Reservation(userId, roomId, startTime, endTime, attendees, BigDecimal.valueOf(attendees * 100L), ReservationStatus.PENDING);
        }
        return reservationDAO.save(newReservation); //最終儲存新預約
    }
}
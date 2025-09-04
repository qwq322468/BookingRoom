package util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;


public class DatabaseUtil {

    private static final String DB_HOST = "localhost";
    private static final String DB_PORT = "3306";
    private static final String DB_NAME = "bookingRoom";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "aaaa";

    public static final String DB_URL = "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/" + DB_NAME +
            "?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true&characterEncoding=UTF-8";

    //獲取資料庫使用者名稱
    public static String getDbUser() {
        return DB_USER;
    }

    // 獲取資料庫密碼
    public static String getDbPass() {
        return DB_PASS;
    }

    //MySQL JDBC
    public static final String JDBC_DRIVER = "com.mysql.cj.jdbc.Driver";

    private static final Logger LOGGER = Logger.getLogger(DatabaseUtil.class.getName());

    // 私有建構子，防止外部直接實例化此工具類。
    private DatabaseUtil() {}

    //獲取一個新的資料庫連接
    public static Connection getConnection() throws SQLException {
        try {
            // 加載 JDBC
            Class.forName(DatabaseUtil.JDBC_DRIVER);
        } catch (ClassNotFoundException e) {
            LOGGER.log(Level.SEVERE, "找不到 MySQL JDBC 。請確保已將 Connector/J 加入 classpath。", e);
            throw new SQLException("找不到 MySQL JDBC 。", e);
        }

        try {
            return DriverManager.getConnection(
                    DatabaseUtil.DB_URL,
                    DatabaseUtil.getDbUser(),
                    DatabaseUtil.getDbPass()
            );
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "無法連接到資料庫！請檢查連接配置和資料庫服務狀態。", e);
            throw e;
        }
    }

    //測試資料庫連接是否可以成功建立
    public static void testConnection() {
        LOGGER.info("正在嘗試連接到資料庫...");
        try (Connection conn = getConnection()) {
            if (conn != null && !conn.isClosed()) {
                LOGGER.info("成功連接到資料庫: " + conn.getCatalog());
            } else {
                LOGGER.warning("建立資料庫連接失敗！");
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "資料庫連接測試失敗。", e);
        }
        LOGGER.info("資料庫連接測試完成。");
    }
}
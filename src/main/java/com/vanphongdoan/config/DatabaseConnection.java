package com.vanphongdoan.config;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class DatabaseConnection {

    private static class DbProfile {
        final String url;
        final String user;
        final String pass;

        DbProfile(String url, String user, String pass) {
            this.url = url;
            this.user = user;
            this.pass = pass;
        }
    }

    private static final ExecutorService RACE_POOL = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "db-connect-race");
        t.setDaemon(true);
        return t;
    });

    static {
        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (ClassNotFoundException e) {
            System.err.println("Không tìm thấy driver SQL Server JDBC!");
        }
    }

    public static Connection getConnection() {
        List<DbProfile> profiles = buildProfiles();
        if (profiles.isEmpty()) return null;

        CompletionService<Connection> ecs = new ExecutorCompletionService<>(RACE_POOL);
        List<Future<Connection>> futures = new ArrayList<>(profiles.size());
        AtomicBoolean winnerFound = new AtomicBoolean(false);

        // Chạy song song tất cả cấu hình cùng lúc, cấu hình nào khớp sẽ về đích ngay lập tức
        for (DbProfile p : profiles) {
            Callable<Connection> task = () -> {
                if (winnerFound.get()) return null;
                try {
                    Connection c = DriverManager.getConnection(p.url, p.user, p.pass);
                    if (c != null && !c.isClosed()) {
                        if (winnerFound.compareAndSet(false, true)) {
                            System.out.println(">>> Kết nối CSDL tức thì với user: " + p.user);
                            return c;
                        } else {
                            try { c.close(); } catch (Exception ignored) {}
                        }
                    }
                } catch (Exception ignored) {}
                return null;
            };
            futures.add(ecs.submit(task));
        }

        Connection winnerConn = null;
        long deadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);

        try {
            for (int i = 0; i < profiles.size(); i++) {
                long remainingNanos = deadlineNanos - System.nanoTime();
                if (remainingNanos <= 0) break;

                Future<Connection> f = ecs.poll(remainingNanos, TimeUnit.NANOSECONDS);
                if (f == null) break;

                Connection c = f.get();
                if (c != null) {
                    winnerConn = c;
                    break;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            for (Future<Connection> f : futures) {
                f.cancel(true);
            }
        }

        if (winnerConn == null) {
            System.err.println(">>> LỖI KẾT NỐI CSDL: Không có cấu hình nào kết nối được tới QL_VanPhongDoan!");
        }
        return winnerConn;
    }

    private static List<DbProfile> buildProfiles() {
        Map<String, DbProfile> uniqueProfiles = new LinkedHashMap<>();

        // 1. Đọc từ file db.properties nếu máy có cấu hình riêng
        try (InputStream is = DatabaseConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (is != null) {
                Properties props = new Properties();
                props.load(is);
                String url = props.getProperty("db.url");
                String user = props.getProperty("db.user");
                String pass = props.getProperty("db.pass");
                if (url != null && !url.trim().isEmpty()) {
                    addProfile(uniqueProfiles, ensureTimeout(url.trim()), user, pass);
                }
            }
        } catch (Exception ignored) {}

        // 2. Các cấu hình chuẩn cho SQL Server Express (SQLEXPRESS)
        String urlExpress = "jdbc:sqlserver://127.0.0.1;instanceName=SQLEXPRESS;databaseName=QL_VanPhongDoan;encrypt=true;trustServerCertificate=true;loginTimeout=1;";
        addProfile(uniqueProfiles, urlExpress, "sa", "123");
        addProfile(uniqueProfiles, urlExpress, "sa", "123456");
        addProfile(uniqueProfiles, urlExpress, "admin_epu", "123");

        // 3. Các cấu hình chuẩn cho SQL Server Default Instance (cổng 1433)
        String urlDefault = "jdbc:sqlserver://127.0.0.1:1433;databaseName=QL_VanPhongDoan;encrypt=true;trustServerCertificate=true;loginTimeout=1;";
        addProfile(uniqueProfiles, urlDefault, "sa", "123");
        addProfile(uniqueProfiles, urlDefault, "sa", "123456");
        addProfile(uniqueProfiles, urlDefault, "admin_epu", "123");

        return new ArrayList<>(uniqueProfiles.values());
    }

    private static void addProfile(Map<String, DbProfile> map, String url, String user, String pass) {
        String key = url + "|" + user + "|" + pass;
        map.putIfAbsent(key, new DbProfile(url, user, pass));
    }

    private static String ensureTimeout(String url) {
        if (!url.toLowerCase().contains("logintimeout=")) {
            return url.endsWith(";") ? url + "loginTimeout=1;" : url + ";loginTimeout=1;";
        }
        return url;
    }
}
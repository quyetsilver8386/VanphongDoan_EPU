package com.vanphongdoan.dao;

import com.vanphongdoan.config.DatabaseConnection;
import com.vanphongdoan.model.SuKien;

import javax.swing.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.List;

public class SuKienDAO {

    private static class DangKySchema {
        String colViTri = null;      // ViTriDangKy hoặc ViTri
        String colTrangThai = null;  // TrangThaiDuyet hoặc TrangThai
        boolean hasNgayDangKy = false;
    }

    private static volatile DangKySchema cachedSchema = null;

    private DangKySchema getDangKySchema(Connection conn) {
        if (cachedSchema != null) return cachedSchema;
        DangKySchema schema = new DangKySchema();
        try (PreparedStatement ps = conn.prepareStatement("SELECT TOP 0 * FROM DangKySuKien");
             ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData meta = rs.getMetaData();
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                String col = meta.getColumnName(i);
                if (col.equalsIgnoreCase("ViTriDangKy") || col.equalsIgnoreCase("ViTri")) {
                    schema.colViTri = col;
                } else if (col.equalsIgnoreCase("TrangThaiDuyet") || col.equalsIgnoreCase("TrangThai")) {
                    schema.colTrangThai = col;
                } else if (col.equalsIgnoreCase("NgayDangKy")) {
                    schema.hasNgayDangKy = true;
                }
            }
            cachedSchema = schema;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return schema;
    }

    public List<SuKien> getAllSuKien() {
        List<SuKien> list = new ArrayList<>();
        String sql = "SELECT * FROM SuKien ORDER BY ID_SuKien ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                SuKien sk = new SuKien();
                sk.setIdSuKien(rs.getInt("ID_SuKien"));
                sk.setTenSuKien(rs.getString("TenSuKien"));
                sk.setNgayToChuc(rs.getString("NgayToChuc"));
                sk.setDiaDiem(rs.getString("DiaDiem"));
                try { sk.setKinhPhi(rs.getDouble("KinhPhi")); } catch (Exception ignored) {}
                try { sk.setViTriTuyen(rs.getString("ViTriTuyen")); } catch (Exception ignored) {}
                sk.setTrangThai(rs.getString("TrangThai"));
                list.add(sk);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean insertSuKien(SuKien sk) {
        String sql = "INSERT INTO SuKien (TenSuKien, NgayToChuc, DiaDiem, KinhPhi, TrangThai, ViTriTuyen) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sk.getTenSuKien());
            ps.setString(2, sk.getNgayToChuc());
            ps.setString(3, sk.getDiaDiem());
            ps.setDouble(4, sk.getKinhPhi());
            ps.setString(5, sk.getTrangThai());
            ps.setString(6, sk.getViTriTuyen());
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateSuKien(SuKien sk) {
        String sql = "UPDATE SuKien SET TenSuKien = ?, NgayToChuc = ?, DiaDiem = ?, KinhPhi = ?, TrangThai = ?, ViTriTuyen = ? WHERE ID_SuKien = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sk.getTenSuKien());
            ps.setString(2, sk.getNgayToChuc());
            ps.setString(3, sk.getDiaDiem());
            ps.setDouble(4, sk.getKinhPhi());
            ps.setString(5, sk.getTrangThai());
            ps.setString(6, sk.getViTriTuyen());
            ps.setInt(7, sk.getIdSuKien());
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteSuKien(int idSuKien) {
        String sql = "DELETE FROM SuKien WHERE ID_SuKien = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSuKien);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // Các phương thức phục vụ giao diện Thành viên (User)
    public List<SuKien> getAllSuKienForUser(String maSV) {
        List<SuKien> list = new ArrayList<>();
        String cleanMaSV = (maSV != null) ? maSV.trim() : "";
        String sql = "SELECT * FROM SuKien ORDER BY NgayToChuc DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            DangKySchema schema = getDangKySchema(conn);

            while (rs.next()) {
                SuKien sk = new SuKien();
                int idSK = rs.getInt("ID_SuKien");
                sk.setIdSuKien(idSK);
                sk.setTenSuKien(rs.getString("TenSuKien"));
                sk.setNgayToChuc(rs.getString("NgayToChuc"));
                sk.setDiaDiem(rs.getString("DiaDiem"));
                try { sk.setKinhPhi(rs.getDouble("KinhPhi")); } catch (Exception ignored) {}
                sk.setTrangThai(rs.getString("TrangThai"));

                String viTri = "";
                try { viTri = rs.getString("ViTriTuyen"); } catch (Exception ignored) {}
                if (viTri == null || viTri.isEmpty()) {
                    try { viTri = rs.getString("DanhSachViTri"); } catch (Exception ignored) {}
                }
                sk.setViTriTuyen(viTri);

                if (!cleanMaSV.isEmpty()) {
                    String sqlDK = "SELECT * FROM DangKySuKien WHERE LTRIM(RTRIM(MaSV)) = ? AND ID_SuKien = ?";
                    try (PreparedStatement psDK = conn.prepareStatement(sqlDK)) {
                        psDK.setString(1, cleanMaSV);
                        psDK.setInt(2, idSK);
                        try (ResultSet rsDK = psDK.executeQuery()) {
                            if (rsDK.next()) {
                                if (schema.colViTri != null) {
                                    sk.setViTriDangKy(rsDK.getString(schema.colViTri));
                                }
                                if (schema.colTrangThai != null) {
                                    sk.setTrangThaiDangKy(rsDK.getString(schema.colTrangThai));
                                }
                            }
                        }
                    } catch (Exception ignored) {}
                }

                list.add(sk);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean dangKySuKien(String maSV, int idSuKien, String viTriDangKy) {
        if (maSV == null || maSV.trim().isEmpty()) {
            JOptionPane.showMessageDialog(null, "Không xác định được Mã SV của tài khoản đang đăng nhập!", "Lỗi tài khoản", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        String cleanMaSV = maSV.trim();
        String cleanViTri = (viTriDangKy != null) ? viTriDangKy.trim() : "";

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return false;
            DangKySchema schema = getDangKySchema(conn);

            // 1. Kiểm tra đã có bản ghi đăng ký trước đó chưa
            String checkSql = "SELECT * FROM DangKySuKien WHERE LTRIM(RTRIM(MaSV)) = ? AND ID_SuKien = ?";
            try (PreparedStatement psCheck = conn.prepareStatement(checkSql)) {
                psCheck.setString(1, cleanMaSV);
                psCheck.setInt(2, idSuKien);
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (rs.next()) {
                        String ttHienTai = (schema.colTrangThai != null) ? rs.getString(schema.colTrangThai) : "";
                        // Nếu trước đó đã hủy hoặc bị từ chối thì cập nhật lại thành Chờ duyệt
                        if (ttHienTai != null && (ttHienTai.equalsIgnoreCase("Đã hủy") || ttHienTai.equalsIgnoreCase("Từ chối"))) {
                            StringBuilder upd = new StringBuilder("UPDATE DangKySuKien SET ");
                            List<String> sets = new ArrayList<>();
                            if (schema.colViTri != null) sets.add(schema.colViTri + " = ?");
                            if (schema.colTrangThai != null) sets.add(schema.colTrangThai + " = N'Chờ duyệt'");
                            if (schema.hasNgayDangKy) sets.add("NgayDangKy = GETDATE()");
                            upd.append(String.join(", ", sets));
                            upd.append(" WHERE LTRIM(RTRIM(MaSV)) = ? AND ID_SuKien = ?");

                            try (PreparedStatement psUpd = conn.prepareStatement(upd.toString())) {
                                int idx = 1;
                                if (schema.colViTri != null) psUpd.setString(idx++, cleanViTri);
                                psUpd.setString(idx++, cleanMaSV);
                                psUpd.setInt(idx, idSuKien);
                                return psUpd.executeUpdate() > 0;
                            }
                        }
                        return false;
                    }
                }
            }

            // 2. Tạo câu INSERT khớp chính xác với các cột thực tế của bảng DangKySuKien
            List<String> cols = new ArrayList<>();
            List<String> vals = new ArrayList<>();
            cols.add("MaSV");
            vals.add("?");
            cols.add("ID_SuKien");
            vals.add("?");

            if (schema.colViTri != null) {
                cols.add(schema.colViTri);
                vals.add("?");
            }
            if (schema.colTrangThai != null) {
                cols.add(schema.colTrangThai);
                vals.add("N'Chờ duyệt'");
            }
            if (schema.hasNgayDangKy) {
                cols.add("NgayDangKy");
                vals.add("GETDATE()");
            }

            String insertSql = "INSERT INTO DangKySuKien (" + String.join(", ", cols) + ") VALUES (" + String.join(", ", vals) + ")";
            try (PreparedStatement psInsert = conn.prepareStatement(insertSql)) {
                int idx = 1;
                psInsert.setString(idx++, cleanMaSV);
                psInsert.setInt(idx++, idSuKien);
                if (schema.colViTri != null) {
                    psInsert.setString(idx, cleanViTri);
                }
                return psInsert.executeUpdate() > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Chi tiết lỗi SQL khi đăng ký sự kiện:\n" + e.getMessage(), "Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    public boolean huyDangKySuKien(String maSV, int idSuKien) {
        String sql = "DELETE FROM DangKySuKien WHERE LTRIM(RTRIM(MaSV)) = ? AND ID_SuKien = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maSV != null ? maSV.trim() : "");
            ps.setInt(2, idSuKien);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean xinHuySuKien(String maSV, int idSuKien, String lyDo, String duongDanMinhChung) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return false;
            DangKySchema schema = getDangKySchema(conn);
            String colTT = (schema.colTrangThai != null) ? schema.colTrangThai : "TrangThaiDuyet";

            String sql = "UPDATE DangKySuKien SET " + colTT + " = N'Chờ hủy' WHERE LTRIM(RTRIM(MaSV)) = ? AND ID_SuKien = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maSV != null ? maSV.trim() : "");
                ps.setInt(2, idSuKien);
                return ps.executeUpdate() > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
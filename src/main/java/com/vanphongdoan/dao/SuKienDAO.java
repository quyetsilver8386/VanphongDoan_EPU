package com.vanphongdoan.dao;

import com.vanphongdoan.config.DatabaseConnection;
import com.vanphongdoan.model.SuKien;

import javax.swing.*;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.List;

public class SuKienDAO {

    private static class SuKienSchema {
        String colViTri = null; // DanhSachViTri hoặc ViTriTuyen
        boolean hasViTriTuyen = false;
        boolean hasDanhSachViTri = false;
    }

    private static class DangKySchema {
        String colViTri = null;      // ViTriDangKy hoặc ViTri
        String colTrangThai = null;  // TrangThaiDuyet hoặc TrangThai
        String colLyDoHuy = null;    // LyDoHuy hoặc GhiChu
        boolean hasNgayDangKy = false;
    }

    private static volatile SuKienSchema cachedSuKienSchema = null;
    private static volatile DangKySchema cachedDangKySchema = null;

    private SuKienSchema getSuKienSchema(Connection conn) {
        if (cachedSuKienSchema != null) return cachedSuKienSchema;
        SuKienSchema schema = new SuKienSchema();
        try (PreparedStatement ps = conn.prepareStatement("SELECT TOP 0 * FROM SuKien");
             ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData meta = rs.getMetaData();
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                String col = meta.getColumnName(i);
                if (col.equalsIgnoreCase("ViTriTuyen")) {
                    schema.hasViTriTuyen = true;
                } else if (col.equalsIgnoreCase("DanhSachViTri")) {
                    schema.hasDanhSachViTri = true;
                }
            }
            if (schema.hasDanhSachViTri) {
                schema.colViTri = "DanhSachViTri";
            } else if (schema.hasViTriTuyen) {
                schema.colViTri = "ViTriTuyen";
            }
            cachedSuKienSchema = schema;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return schema;
    }

    private DangKySchema getDangKySchema(Connection conn) {
        if (cachedDangKySchema != null) return cachedDangKySchema;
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
                } else if (col.equalsIgnoreCase("LyDoHuy") || col.equalsIgnoreCase("GhiChu")) {
                    schema.colLyDoHuy = col;
                } else if (col.equalsIgnoreCase("NgayDangKy")) {
                    schema.hasNgayDangKy = true;
                }
            }
            cachedDangKySchema = schema;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return schema;
    }

    private Date parseSqlDateSafe(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) return null;
        String s = dateStr.trim();
        if (s.length() >= 10) s = s.substring(0, 10);
        s = s.replace('/', '-');
        try {
            return Date.valueOf(s); // yyyy-MM-dd
        } catch (Exception ignored) {
            return null;
        }
    }

    public List<SuKien> getAllSuKien() {
        List<SuKien> list = new ArrayList<>();
        String sql = "SELECT * FROM SuKien ORDER BY ID_SuKien ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            SuKienSchema skSchema = getSuKienSchema(conn);
            while (rs.next()) {
                SuKien sk = new SuKien();
                sk.setIdSuKien(rs.getInt("ID_SuKien"));
                sk.setTenSuKien(rs.getString("TenSuKien"));
                sk.setNgayToChuc(rs.getString("NgayToChuc"));
                sk.setDiaDiem(rs.getString("DiaDiem"));
                try { sk.setKinhPhi(rs.getDouble("KinhPhi")); } catch (Exception ignored) {}
                if (skSchema.colViTri != null) {
                    try { sk.setViTriTuyen(rs.getString(skSchema.colViTri)); } catch (Exception ignored) {}
                }
                sk.setTrangThai(rs.getString("TrangThai"));
                list.add(sk);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean insertSuKien(SuKien sk) {
        String cleanViTri = (sk.getViTriTuyen() != null) ? sk.getViTriTuyen().trim() : "";
        String cleanDiaDiem = (sk.getDiaDiem() != null) ? sk.getDiaDiem().trim() : "";
        String cleanTrangThai = (sk.getTrangThai() != null && !sk.getTrangThai().trim().isEmpty())
                ? sk.getTrangThai().trim() : "Sắp diễn ra";
        Date sqlDate = parseSqlDateSafe(sk.getNgayToChuc());
        if (sqlDate == null) return false;

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return false;
            SuKienSchema skSchema = getSuKienSchema(conn);

            List<String> cols = new ArrayList<>();
            List<String> placeholders = new ArrayList<>();
            cols.add("TenSuKien"); placeholders.add("?");
            cols.add("NgayToChuc"); placeholders.add("?");
            cols.add("DiaDiem"); placeholders.add("?");
            cols.add("KinhPhi"); placeholders.add("?");
            cols.add("TrangThai"); placeholders.add("?");

            if (skSchema.hasDanhSachViTri) {
                cols.add("DanhSachViTri"); placeholders.add("?");
            }
            if (skSchema.hasViTriTuyen) {
                cols.add("ViTriTuyen"); placeholders.add("?");
            }

            String sql = "INSERT INTO SuKien (" + String.join(", ", cols) + ") VALUES (" + String.join(", ", placeholders) + ")";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                int idx = 1;
                ps.setString(idx++, sk.getTenSuKien());
                ps.setDate(idx++, sqlDate);
                ps.setString(idx++, cleanDiaDiem);
                ps.setDouble(idx++, sk.getKinhPhi());
                ps.setString(idx++, cleanTrangThai);
                if (skSchema.hasDanhSachViTri) ps.setString(idx++, cleanViTri);
                if (skSchema.hasViTriTuyen) ps.setString(idx++, cleanViTri);
                return ps.executeUpdate() > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateSuKien(SuKien sk) {
        String cleanViTri = (sk.getViTriTuyen() != null) ? sk.getViTriTuyen().trim() : "";
        String cleanDiaDiem = (sk.getDiaDiem() != null) ? sk.getDiaDiem().trim() : "";
        String cleanTrangThai = (sk.getTrangThai() != null && !sk.getTrangThai().trim().isEmpty())
                ? sk.getTrangThai().trim() : "Sắp diễn ra";
        Date sqlDate = parseSqlDateSafe(sk.getNgayToChuc());
        if (sqlDate == null) return false;

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return false;
            SuKienSchema skSchema = getSuKienSchema(conn);

            List<String> sets = new ArrayList<>();
            sets.add("TenSuKien = ?");
            sets.add("NgayToChuc = ?");
            sets.add("DiaDiem = ?");
            sets.add("KinhPhi = ?");
            sets.add("TrangThai = ?");
            if (skSchema.hasDanhSachViTri) sets.add("DanhSachViTri = ?");
            if (skSchema.hasViTriTuyen) sets.add("ViTriTuyen = ?");

            String sql = "UPDATE SuKien SET " + String.join(", ", sets) + " WHERE ID_SuKien = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                int idx = 1;
                ps.setString(idx++, sk.getTenSuKien());
                ps.setDate(idx++, sqlDate);
                ps.setString(idx++, cleanDiaDiem);
                ps.setDouble(idx++, sk.getKinhPhi());
                ps.setString(idx++, cleanTrangThai);
                if (skSchema.hasDanhSachViTri) ps.setString(idx++, cleanViTri);
                if (skSchema.hasViTriTuyen) ps.setString(idx++, cleanViTri);
                ps.setInt(idx, sk.getIdSuKien());
                return ps.executeUpdate() > 0;
            }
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

            SuKienSchema skSchema = getSuKienSchema(conn);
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
                if (skSchema.colViTri != null) {
                    try { viTri = rs.getString(skSchema.colViTri); } catch (Exception ignored) {}
                }
                sk.setViTriTuyen(viTri != null ? viTri : "");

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

            String checkSql = "SELECT * FROM DangKySuKien WHERE LTRIM(RTRIM(MaSV)) = ? AND ID_SuKien = ?";
            try (PreparedStatement psCheck = conn.prepareStatement(checkSql)) {
                psCheck.setString(1, cleanMaSV);
                psCheck.setInt(2, idSuKien);
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (rs.next()) {
                        String ttHienTai = (schema.colTrangThai != null) ? rs.getString(schema.colTrangThai) : "";
                        if (ttHienTai != null && (ttHienTai.equalsIgnoreCase("Đã hủy") || ttHienTai.equalsIgnoreCase("Từ chối"))) {
                            StringBuilder upd = new StringBuilder("UPDATE DangKySuKien SET ");
                            List<String> sets = new ArrayList<>();
                            if (schema.colViTri != null) sets.add(schema.colViTri + " = ?");
                            if (schema.colTrangThai != null) sets.add(schema.colTrangThai + " = N'Chờ duyệt'");
                            if (schema.colLyDoHuy != null) sets.add(schema.colLyDoHuy + " = NULL");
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

            List<String> cols = new ArrayList<>();
            List<String> vals = new ArrayList<>();
            cols.add("MaSV"); vals.add("?");
            cols.add("ID_SuKien"); vals.add("?");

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

            StringBuilder sql = new StringBuilder("UPDATE DangKySuKien SET " + colTT + " = N'Chờ hủy'");
            if (schema.colLyDoHuy != null) {
                sql.append(", ").append(schema.colLyDoHuy).append(" = ?");
            }
            sql.append(" WHERE LTRIM(RTRIM(MaSV)) = ? AND ID_SuKien = ?");

            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                int idx = 1;
                if (schema.colLyDoHuy != null) {
                    String noiDungLyDo = (lyDo != null && !lyDo.trim().isEmpty()) ? lyDo.trim() : "Xin hủy tham gia";
                    ps.setString(idx++, noiDungLyDo);
                }
                ps.setString(idx++, maSV != null ? maSV.trim() : "");
                ps.setInt(idx, idSuKien);
                return ps.executeUpdate() > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // 1. Lấy danh sách nhân sự tham gia / xin hủy của 1 sự kiện
    public List<Object[]> getDanhSachThamGiaBySuKien(int idSuKien) {
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return list;
            DangKySchema schema = getDangKySchema(conn);

            String exprViTri = (schema.colViTri != null) ? "ISNULL(dk." + schema.colViTri + ", '')" : "''";
            String exprTT = (schema.colTrangThai != null) ? "ISNULL(dk." + schema.colTrangThai + ", N'Đã đăng ký')" : "N'Đã đăng ký'";
            String exprLyDo = (schema.colLyDoHuy != null) ? "ISNULL(dk." + schema.colLyDoHuy + ", '')" : "''";
            String orderBy = (schema.colTrangThai != null)
                    ? "ORDER BY CASE WHEN dk." + schema.colTrangThai + " LIKE N'%hủy%' THEN 0 ELSE 1 END, dk.MaSV ASC"
                    : "ORDER BY dk.MaSV ASC";

            String sql = "SELECT dk.MaSV, ISNULL(ns.HoTen, '') AS HoTen, ISNULL(ns.Lop, '') AS Lop, "
                       + exprViTri + " AS ViTri, " + exprTT + " AS TrangThai, " + exprLyDo + " AS LyDoHuy "
                       + "FROM DangKySuKien dk "
                       + "LEFT JOIN NhanSu ns ON LTRIM(RTRIM(dk.MaSV)) = LTRIM(RTRIM(ns.MaSV)) "
                       + "WHERE dk.ID_SuKien = ? " + orderBy;

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idSuKien);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(new Object[]{
                                rs.getString("MaSV"),
                                rs.getString("HoTen"),
                                rs.getString("Lop"),
                                rs.getString("ViTri"),
                                rs.getString("TrangThai"),
                                rs.getString("LyDoHuy")
                        });
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // 2. Phân công mới hoặc đổi vị trí đảm nhận cho nhân sự trong sự kiện
    public boolean phanCongHoacDoiViTri(int idSuKien, String maSV, String viTri) {
        String cleanMaSV = (maSV != null) ? maSV.trim() : "";
        if (cleanMaSV.isEmpty()) return false;

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return false;
            DangKySchema schema = getDangKySchema(conn);

            String checkSql = "SELECT COUNT(*) FROM DangKySuKien WHERE ID_SuKien = ? AND LTRIM(RTRIM(MaSV)) = ?";
            try (PreparedStatement psCheck = conn.prepareStatement(checkSql)) {
                psCheck.setInt(1, idSuKien);
                psCheck.setString(2, cleanMaSV);
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        List<String> sets = new ArrayList<>();
                        if (schema.colViTri != null) sets.add(schema.colViTri + " = ?");
                        if (schema.colTrangThai != null) sets.add(schema.colTrangThai + " = N'Đã phân công'");
                        if (schema.colLyDoHuy != null) sets.add(schema.colLyDoHuy + " = NULL");
                        if (sets.isEmpty()) return true;

                        String updSql = "UPDATE DangKySuKien SET " + String.join(", ", sets)
                                      + " WHERE ID_SuKien = ? AND LTRIM(RTRIM(MaSV)) = ?";
                        try (PreparedStatement psUpd = conn.prepareStatement(updSql)) {
                            int idx = 1;
                            if (schema.colViTri != null) psUpd.setString(idx++, viTri);
                            psUpd.setInt(idx++, idSuKien);
                            psUpd.setString(idx, cleanMaSV);
                            return psUpd.executeUpdate() > 0;
                        }
                    } else {
                        List<String> cols = new ArrayList<>();
                        List<String> vals = new ArrayList<>();
                        cols.add("MaSV"); vals.add("?");
                        cols.add("ID_SuKien"); vals.add("?");
                        if (schema.colViTri != null) { cols.add(schema.colViTri); vals.add("?"); }
                        if (schema.colTrangThai != null) { cols.add(schema.colTrangThai); vals.add("N'Đã phân công'"); }
                        if (schema.hasNgayDangKy) { cols.add("NgayDangKy"); vals.add("GETDATE()"); }

                        String insSql = "INSERT INTO DangKySuKien (" + String.join(", ", cols) + ") VALUES (" + String.join(", ", vals) + ")";
                        try (PreparedStatement psIns = conn.prepareStatement(insSql)) {
                            int idx = 1;
                            psIns.setString(idx++, cleanMaSV);
                            psIns.setInt(idx++, idSuKien);
                            if (schema.colViTri != null) psIns.setString(idx, viTri);
                            return psIns.executeUpdate() > 0;
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // 3. Đồng ý duyệt hủy đăng ký hoặc hủy phân công (xóa khỏi danh sách tham gia sự kiện)
    public boolean huyHoacDuyetHuyThamGia(int idSuKien, String maSV) {
        return huyDangKySuKien(maSV, idSuKien);
    }

    // 4. Từ chối yêu cầu xin hủy (giữ nguyên đăng ký và xóa lý do xin hủy)
    public boolean tuChoiHuyThamGia(int idSuKien, String maSV) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return false;
            DangKySchema schema = getDangKySchema(conn);
            String colTT = (schema.colTrangThai != null) ? schema.colTrangThai : "TrangThaiDuyet";

            StringBuilder sql = new StringBuilder("UPDATE DangKySuKien SET " + colTT + " = N'Đã duyệt'");
            if (schema.colLyDoHuy != null) {
                sql.append(", ").append(schema.colLyDoHuy).append(" = NULL");
            }
            sql.append(" WHERE ID_SuKien = ? AND LTRIM(RTRIM(MaSV)) = ?");

            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                ps.setInt(1, idSuKien);
                ps.setString(2, maSV != null ? maSV.trim() : "");
                return ps.executeUpdate() > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // 5. Xóa toàn bộ lượt đăng ký thuộc sự kiện trước khi xóa sự kiện
    public void deleteBySuKien(int idSuKien) {
        String sql = "DELETE FROM DangKySuKien WHERE ID_SuKien = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSuKien);
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
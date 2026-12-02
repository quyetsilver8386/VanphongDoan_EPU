package com.vanphongdoan.dao;

import com.vanphongdoan.config.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TruyenThongDAO {

    public List<Object[]> getAll() {
        List<Object[]> list = new ArrayList<>();
        String sql = "SELECT nv.ID_NhiemVu, nv.TenNhiemVu, " +
                     "ISNULL(ns.HoTen + ' - ' + nv.MaSV_DuocGiao, nv.MaSV_DuocGiao) AS NguoiPhuTrach, " +
                     "nv.HanChot, nv.TrangThai, ISNULL(nv.GhiChu, '') AS GhiChu " +
                     "FROM NhiemVuTruyenThong nv " +
                     "LEFT JOIN NhanSu ns ON LTRIM(RTRIM(nv.MaSV_DuocGiao)) = LTRIM(RTRIM(ns.MaSV)) " +
                     "ORDER BY nv.ID_NhiemVu DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Object[]{
                    String.valueOf(rs.getInt("ID_NhiemVu")),
                    rs.getString("TenNhiemVu"),
                    rs.getString("NguoiPhuTrach") != null ? rs.getString("NguoiPhuTrach") : "",
                    rs.getDate("HanChot") != null ? rs.getDate("HanChot").toString() : "",
                    rs.getString("TrangThai"),
                    rs.getString("GhiChu")
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private String extractMaSV(String nguoiPhuTrach) {
        if (nguoiPhuTrach == null) return null;
        String val = nguoiPhuTrach;
        if (val.contains("-")) {
            val = val.substring(val.lastIndexOf("-") + 1);
        }
        val = val.trim();
        return val.isEmpty() ? null : val;
    }

    private Date parseSqlDate(String hanChot) {
        if (hanChot == null || hanChot.trim().isEmpty()) return null;
        String s = hanChot.trim().replace('/', '-');
        if (s.length() >= 10) s = s.substring(0, 10);
        return Date.valueOf(s); // yyyy-MM-dd
    }

    public boolean insert(String tenNhiemVu, String nguoiPhuTrach, String hanChot, String trangThai, String ghiChu) {
        String sql = "INSERT INTO NhiemVuTruyenThong (TenNhiemVu, MaSV_DuocGiao, HanChot, TrangThai, GhiChu) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setNString(1, tenNhiemVu.trim());
            ps.setString(2, extractMaSV(nguoiPhuTrach));

            Date sqlDate = parseSqlDate(hanChot);
            if (sqlDate == null) ps.setNull(3, Types.DATE);
            else ps.setDate(3, sqlDate);

            ps.setNString(4, trangThai);
            ps.setNString(5, ghiChu != null ? ghiChu : "");
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean update(int idNhiemVu, String tenNhiemVu, String nguoiPhuTrach, String hanChot, String trangThai, String ghiChu) {
        String sql = "UPDATE NhiemVuTruyenThong SET TenNhiemVu = ?, MaSV_DuocGiao = ?, HanChot = ?, TrangThai = ?, GhiChu = ? WHERE ID_NhiemVu = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setNString(1, tenNhiemVu.trim());
            ps.setString(2, extractMaSV(nguoiPhuTrach));

            Date sqlDate = parseSqlDate(hanChot);
            if (sqlDate == null) ps.setNull(3, Types.DATE);
            else ps.setDate(3, sqlDate);

            ps.setNString(4, trangThai);
            ps.setNString(5, ghiChu != null ? ghiChu : "");
            ps.setInt(6, idNhiemVu);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // Lấy danh sách nhiệm vụ của đúng thành viên (tự động khớp MaSV, TenDangNhap hoặc HoTen)
    public List<Object[]> getByMember(String maSV, String tenDangNhap, String hoTen) {
        List<Object[]> list = new ArrayList<>();
        String m = (maSV != null) ? maSV.trim() : "";
        String u = (tenDangNhap != null) ? tenDangNhap.trim() : "";
        String h = (hoTen != null) ? hoTen.trim() : "";

        String sql = "SELECT nv.ID_NhiemVu, nv.TenNhiemVu, nv.HanChot, nv.TrangThai, ISNULL(nv.GhiChu, '') AS GhiChu " +
                     "FROM NhiemVuTruyenThong nv " +
                     "LEFT JOIN NhanSu ns ON LTRIM(RTRIM(nv.MaSV_DuocGiao)) = LTRIM(RTRIM(ns.MaSV)) " +
                     "WHERE (LTRIM(RTRIM(nv.MaSV_DuocGiao)) = ? AND ? <> '') " +
                     "   OR (LTRIM(RTRIM(ns.TenDangNhap)) = ? AND ? <> '') " +
                     "   OR (LTRIM(RTRIM(nv.MaSV_DuocGiao)) = ? AND ? <> '') " +
                     "   OR (nv.MaSV_DuocGiao LIKE ? AND ? <> '') " +
                     "ORDER BY nv.ID_NhiemVu DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, m); ps.setString(2, m);
            ps.setString(3, u); ps.setString(4, u);
            ps.setString(5, u); ps.setString(6, u);
            ps.setNString(7, "%" + h + "%"); ps.setNString(8, h);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Object[]{
                        rs.getInt("ID_NhiemVu"),
                        rs.getString("TenNhiemVu"),
                        rs.getDate("HanChot") != null ? rs.getDate("HanChot").toString() : "Không thời hạn",
                        rs.getString("TrangThai"),
                        rs.getString("GhiChu")
                    });
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // Thành viên cập nhật nhanh trạng thái tiến độ
    public boolean updateStatus(int idNhiemVu, String trangThai) {
        String sql = "UPDATE NhiemVuTruyenThong SET TrangThai = ? WHERE ID_NhiemVu = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setNString(1, trangThai);
            ps.setInt(2, idNhiemVu);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    // Thành viên cập nhật đồng thời trạng thái tiến độ và ghi chú / link nộp bài
    public boolean updateProgress(int idNhiemVu, String trangThai, String ghiChu) {
        String sql = "UPDATE NhiemVuTruyenThong SET TrangThai = ?, GhiChu = ? WHERE ID_NhiemVu = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setNString(1, trangThai);
            ps.setNString(2, ghiChu != null ? ghiChu.trim() : "");
            ps.setInt(3, idNhiemVu);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean delete(int idNhiemVu) {
        String sql = "DELETE FROM NhiemVuTruyenThong WHERE ID_NhiemVu = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idNhiemVu);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
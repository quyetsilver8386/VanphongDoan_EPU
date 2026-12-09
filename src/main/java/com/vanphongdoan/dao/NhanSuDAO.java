package com.vanphongdoan.dao;

import com.vanphongdoan.config.DatabaseConnection;
import com.vanphongdoan.model.NhanSu;
import com.vanphongdoan.model.PhanQuyen;

import javax.swing.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NhanSuDAO {

    // Đọc danh sách tên cột thực tế của bảng NhanSu để tránh lỗi lệch schema (VaiTro, Khoa)
    private Set<String> getNhanSuColumns(Connection conn) {
        Set<String> cols = new HashSet<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT TOP 0 * FROM NhanSu");
             ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData meta = rs.getMetaData();
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                cols.add(meta.getColumnName(i).toLowerCase());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return cols;
    }

    // 1. LẤY TOÀN BỘ DANH SÁCH NHÂN SỰ (Dùng cho màn hình Quản lý nhân sự)
    public List<NhanSu> getAllNhanSu() {
        List<NhanSu> list = new ArrayList<>();
        String sql = "SELECT * FROM NhanSu";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapResultSetToNhanSu(rs));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // 2. LẤY DANH SÁCH NHÂN SỰ THEO BAN
    public List<NhanSu> getNhanSuByBan(Integer idBan) {
        List<NhanSu> list = new ArrayList<>();
        if (idBan == null || idBan == 0) {
            return getAllNhanSu();
        }
        String sql = "SELECT * FROM NhanSu WHERE ID_Ban = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idBan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToNhanSu(rs));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // 2B. LẤY DANH SÁCH CHỈ GỒM THÀNH VIÊN ĐANG HOẠT ĐỘNG (ID_VaiTro = 3) ĐỂ PHÂN CÔNG
    public List<NhanSu> getAllThanhVien() {
        List<NhanSu> list = new ArrayList<>();
        String sql = "SELECT * FROM NhanSu WHERE ID_VaiTro = 3 AND TrangThai = 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapResultSetToNhanSu(rs));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // 2C. LẤY DANH SÁCH THÀNH VIÊN ĐANG HOẠT ĐỘNG THEO BAN (ID_VaiTro = 3)
    public List<NhanSu> getThanhVienByBan(Integer idBan) {
        List<NhanSu> list = new ArrayList<>();
        if (idBan == null || idBan == 0) {
            return getAllThanhVien();
        }
        String sql = "SELECT * FROM NhanSu WHERE ID_VaiTro = 3 AND TrangThai = 1 AND ID_Ban = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idBan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToNhanSu(rs));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // 3. THÊM MỚI NHÂN SỰ (Lưu mật khẩu thuần, mặc định 123456 & kiểm tra cột động)
    public boolean insertNhanSu(NhanSu ns) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return false;

            Set<String> cols = getNhanSuColumns(conn);
            boolean hasKhoa = cols.contains("khoa");
            boolean hasVaiTro = cols.contains("vaitro");

            StringBuilder sql = new StringBuilder(
                "INSERT INTO NhanSu (MaSV, MatKhau, HoTen, Lop, SoDienThoai, TrangThai, ID_VaiTro, ID_Ban, TenDangNhap"
            );
            StringBuilder values = new StringBuilder("VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?");

            if (hasKhoa) {
                sql.append(", Khoa");
                values.append(", ?");
            }
            if (hasVaiTro) {
                sql.append(", VaiTro");
                values.append(", ?");
            }
            sql.append(") ").append(values).append(")");

            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                String rawPass = (ns.getMatKhau() != null && !ns.getMatKhau().trim().isEmpty())
                        ? ns.getMatKhau().trim() : "123456";

                int idx = 1;
                ps.setString(idx++, ns.getMaSV());
                ps.setString(idx++, rawPass);
                ps.setString(idx++, ns.getHoTen());
                ps.setString(idx++, ns.getLop());
                ps.setString(idx++, ns.getSoDienThoai());
                ps.setBoolean(idx++, ns.isTrangThai());
                ps.setInt(idx++, ns.getIdVaiTro());

                if (ns.getIdBan() != null && ns.getIdBan() > 0) {
                    ps.setInt(idx++, ns.getIdBan());
                } else {
                    ps.setNull(idx++, Types.INTEGER);
                }

                ps.setString(idx++, ns.getTenDangNhap());

                if (hasKhoa) {
                    ps.setString(idx++, ns.getKhoa());
                }
                if (hasVaiTro) {
                    String tenVaiTro = "Thành viên";
                    if (ns.getIdVaiTro() == 1) tenVaiTro = "Admin";
                    else if (ns.getIdVaiTro() == 2) tenVaiTro = "Ban Điều hành";
                    ps.setString(idx++, tenVaiTro);
                }

                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            String msg = e.getMessage();
            if (msg != null && msg.contains("UQ_NhanSu_TenDangNhap")) {
                JOptionPane.showMessageDialog(null,
                        "Tên đăng nhập '" + ns.getTenDangNhap() + "' đã tồn tại! Vui lòng nhập tên khác.",
                        "Trùng dữ liệu", JOptionPane.WARNING_MESSAGE);
            } else if (msg != null && msg.contains("PRIMARY KEY")) {
                JOptionPane.showMessageDialog(null,
                        "Mã SV / Cán bộ '" + ns.getMaSV() + "' đã tồn tại trong hệ thống!",
                        "Trùng dữ liệu", JOptionPane.WARNING_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(null, "Lỗi CSDL khi thêm:\n" + msg, "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // 4. CẬP NHẬT NHÂN SỰ THEO MASV (Tự động bỏ qua cột Khoa/VaiTro nếu DB không có)
    public boolean updateNhanSu(NhanSu ns) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return false;

            Set<String> cols = getNhanSuColumns(conn);
            boolean hasKhoa = cols.contains("khoa");
            boolean hasVaiTro = cols.contains("vaitro");

            StringBuilder sql = new StringBuilder(
                "UPDATE NhanSu SET HoTen = ?, Lop = ?, SoDienThoai = ?, ID_VaiTro = ?, ID_Ban = ?, TrangThai = ?"
            );
            if (hasKhoa) {
                sql.append(", Khoa = ?");
            }
            if (hasVaiTro) {
                sql.append(", VaiTro = ?");
            }
            sql.append(" WHERE LTRIM(RTRIM(MaSV)) = ?");

            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                int idx = 1;
                ps.setString(idx++, ns.getHoTen());
                ps.setString(idx++, ns.getLop());
                ps.setString(idx++, ns.getSoDienThoai());
                ps.setInt(idx++, ns.getIdVaiTro());

                if (ns.getIdBan() != null && ns.getIdBan() > 0) {
                    ps.setInt(idx++, ns.getIdBan());
                } else {
                    ps.setNull(idx++, Types.INTEGER);
                }

                ps.setBoolean(idx++, ns.isTrangThai());

                if (hasKhoa) {
                    ps.setString(idx++, ns.getKhoa());
                }
                if (hasVaiTro) {
                    String tenVaiTro = "Thành viên";
                    if (ns.getIdVaiTro() == 1) tenVaiTro = "Admin";
                    else if (ns.getIdVaiTro() == 2) tenVaiTro = "Ban Điều hành";
                    ps.setString(idx++, tenVaiTro);
                }

                ps.setString(idx++, ns.getMaSV() != null ? ns.getMaSV().trim() : "");

                return ps.executeUpdate() > 0;
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Chi tiết lỗi SQL:\n" + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
            return false;
        }
    }

    // 5. XÓA NHÂN SỰ THEO MASV
    public boolean delete(String maSV) {
        String sql = "DELETE FROM NhanSu WHERE MaSV = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maSV);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // 6. TÌM KIẾM NHÂN SỰ
    public List<NhanSu> search(String keyword) {
        List<NhanSu> list = new ArrayList<>();
        String sql = "SELECT * FROM NhanSu WHERE TenDangNhap LIKE ? OR MaSV LIKE ? OR HoTen LIKE ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String searchPattern = "%" + keyword + "%";
            ps.setString(1, searchPattern);
            ps.setString(2, searchPattern);
            ps.setString(3, searchPattern);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToNhanSu(rs));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // 7. KIỂM TRA ĐĂNG NHẬP (Hỗ trợ đăng nhập bằng cả TenDangNhap lẫn MaSV)
    public NhanSu checkLogin(String username, String password) {
        String sql = "SELECT * FROM NhanSu WHERE (RTRIM(LTRIM(TenDangNhap)) = ? OR RTRIM(LTRIM(MaSV)) = ?) "
                   + "AND RTRIM(LTRIM(MatKhau)) = ? AND TrangThai = 1";
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return null;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, username.trim());
            ps.setString(3, password.trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToNhanSu(rs);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    // 8. LẤY THÔNG TIN PHÂN QUYỀN (Tra cứu được bằng cả TenDangNhap lẫn MaSV)
    public PhanQuyen getPhanQuyenByUsername(String usernameOrMaSV) {
        if (usernameOrMaSV == null || usernameOrMaSV.trim().isEmpty()) return null;
        String key = usernameOrMaSV.trim();
        String sql = "SELECT pq.TenDangNhap, pq.QuyenDoiNgoai, pq.QuyenSuKien, pq.QuyenTruyenThong, pq.QuyenXuatBaoCao "
                   + "FROM PhanQuyenBanDieuHanh pq "
                   + "LEFT JOIN NhanSu ns ON LTRIM(RTRIM(pq.TenDangNhap)) = LTRIM(RTRIM(ns.MaSV)) "
                   + "WHERE LTRIM(RTRIM(pq.TenDangNhap)) = ? "
                   + "   OR LTRIM(RTRIM(ns.TenDangNhap)) = ? "
                   + "   OR LTRIM(RTRIM(ns.MaSV)) = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, key);
            ps.setString(3, key);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    PhanQuyen pq = new PhanQuyen();
                    pq.setTenDangNhap(rs.getString("TenDangNhap").trim());
                    pq.setQuyenDoiNgoai(rs.getBoolean("QuyenDoiNgoai"));
                    pq.setQuyenSuKien(rs.getBoolean("QuyenSuKien"));
                    pq.setQuyenTruyenThong(rs.getBoolean("QuyenTruyenThong"));
                    pq.setQuyenXuatBaoCao(rs.getBoolean("QuyenXuatBaoCao"));
                    return pq;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    // 9. LƯU THÔNG TIN PHÂN QUYỀN (Ánh xạ sang MaSV để khớp khóa ngoại FK_PhanQuyen_NhanSu)
    public boolean savePhanQuyen(PhanQuyen pq) {
        if (pq == null || pq.getTenDangNhap() == null || pq.getTenDangNhap().trim().isEmpty()) {
            return false;
        }
        String inputUser = pq.getTenDangNhap().trim();

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return false;

            String targetMaSV = inputUser;
            String findMaSvSql = "SELECT MaSV FROM NhanSu "
                               + "WHERE LTRIM(RTRIM(TenDangNhap)) = ? OR LTRIM(RTRIM(MaSV)) = ?";
            try (PreparedStatement psFind = conn.prepareStatement(findMaSvSql)) {
                psFind.setString(1, inputUser);
                psFind.setString(2, inputUser);
                try (ResultSet rs = psFind.executeQuery()) {
                    if (rs.next() && rs.getString("MaSV") != null) {
                        targetMaSV = rs.getString("MaSV").trim();
                    }
                }
            }

            boolean exists = false;
            String checkSql = "SELECT COUNT(*) FROM PhanQuyenBanDieuHanh WHERE LTRIM(RTRIM(TenDangNhap)) = ?";
            try (PreparedStatement psCheck = conn.prepareStatement(checkSql)) {
                psCheck.setString(1, targetMaSV);
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (rs.next()) {
                        exists = rs.getInt(1) > 0;
                    }
                }
            }

            if (exists) {
                String updateSql = "UPDATE PhanQuyenBanDieuHanh "
                                 + "SET QuyenDoiNgoai = ?, QuyenSuKien = ?, QuyenTruyenThong = ?, QuyenXuatBaoCao = ? "
                                 + "WHERE LTRIM(RTRIM(TenDangNhap)) = ?";
                try (PreparedStatement psUpd = conn.prepareStatement(updateSql)) {
                    psUpd.setBoolean(1, pq.isQuyenDoiNgoai());
                    psUpd.setBoolean(2, pq.isQuyenSuKien());
                    psUpd.setBoolean(3, pq.isQuyenTruyenThong());
                    psUpd.setBoolean(4, pq.isQuyenXuatBaoCao());
                    psUpd.setString(5, targetMaSV);
                    return psUpd.executeUpdate() > 0;
                }
            } else {
                String insertSql = "INSERT INTO PhanQuyenBanDieuHanh "
                                 + "(TenDangNhap, QuyenDoiNgoai, QuyenSuKien, QuyenTruyenThong, QuyenXuatBaoCao) "
                                 + "VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement psIns = conn.prepareStatement(insertSql)) {
                    psIns.setString(1, targetMaSV);
                    psIns.setBoolean(2, pq.isQuyenDoiNgoai());
                    psIns.setBoolean(3, pq.isQuyenSuKien());
                    psIns.setBoolean(4, pq.isQuyenTruyenThong());
                    psIns.setBoolean(5, pq.isQuyenXuatBaoCao());
                    return psIns.executeUpdate() > 0;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Chi tiết lỗi SQL khi lưu phân quyền:\n" + e.getMessage(), "Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    // 10. ĐỔI TRẠNG THÁI TÀI KHOẢN (Khớp cả TenDangNhap và MaSV)
    public boolean toggleTrangThai(String tenDangNhapOrMaSV, boolean trangThaiMoi) {
        String sql = "UPDATE NhanSu SET TrangThai = ? WHERE TenDangNhap = ? OR MaSV = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, trangThaiMoi);
            ps.setString(2, tenDangNhapOrMaSV);
            ps.setString(3, tenDangNhapOrMaSV);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // 11. RESET MẬT KHẨU (Lưu dạng văn bản thuần)
    public boolean resetMatKhau(String tenDangNhapOrMaSV, String matKhauMoi) {
        String sql = "UPDATE NhanSu SET MatKhau = ? WHERE LTRIM(RTRIM(TenDangNhap)) = ? OR LTRIM(RTRIM(MaSV)) = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, matKhauMoi.trim());
            ps.setString(2, tenDangNhapOrMaSV.trim());
            ps.setString(3, tenDangNhapOrMaSV.trim());
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // HÀM CHUYỂN ĐỔI AN TOÀN TỪ RESULTSET SANG MODEL (Đọc đầy đủ TenDangNhap và Khoa)
    private NhanSu mapResultSetToNhanSu(ResultSet rs) throws Exception {
        NhanSu ns = new NhanSu();
        ns.setMaSV(rs.getString("MaSV"));

        String tenDN = rs.getString("TenDangNhap");
        ns.setTenDangNhap((tenDN != null && !tenDN.trim().isEmpty()) ? tenDN.trim() : rs.getString("MaSV"));

        ns.setMatKhau(rs.getString("MatKhau"));
        ns.setHoTen(rs.getString("HoTen"));
        try { ns.setKhoa(rs.getString("Khoa")); } catch (Exception ignored) {}
        ns.setLop(rs.getString("Lop"));
        ns.setSoDienThoai(rs.getString("SoDienThoai"));
        ns.setIdVaiTro(rs.getInt("ID_VaiTro"));
        try { ns.setTenVaiTro(rs.getString("VaiTro")); } catch (Exception ignored) {}

        int idBan = rs.getInt("ID_Ban");
        ns.setIdBan(rs.wasNull() ? null : idBan);

        ns.setTrangThai(rs.getBoolean("TrangThai"));
        return ns;
    }

    // 12. ĐỔI MẬT KHẨU CHO THÀNH VIÊN (Lưu dạng văn bản thuần)
    public boolean doiMatKhau(String tenDangNhap, String matKhauCu, String matKhauMoi) {
        String sql = "UPDATE NhanSu SET MatKhau = ? WHERE (LTRIM(RTRIM(TenDangNhap)) = ? OR LTRIM(RTRIM(MaSV)) = ?) AND LTRIM(RTRIM(MatKhau)) = ?";
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return false;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, matKhauMoi.trim());
            pstmt.setString(2, tenDangNhap.trim());
            pstmt.setString(3, tenDangNhap.trim());
            pstmt.setString(4, matKhauCu.trim());

            return pstmt.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
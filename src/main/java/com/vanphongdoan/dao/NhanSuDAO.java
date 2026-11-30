package com.vanphongdoan.dao;

import com.vanphongdoan.config.DatabaseConnection;
import com.vanphongdoan.model.NhanSu;
import com.vanphongdoan.model.PhanQuyen;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class NhanSuDAO {

    private static final String BASE_SELECT =
            "SELECT ns.*, vt.TenVaiTro, b.TenBan " +
            "FROM NhanSu ns " +
            "LEFT JOIN VaiTro vt ON ns.ID_VaiTro = vt.ID_VaiTro " +
            "LEFT JOIN BanChuyenMon b ON ns.ID_Ban = b.ID_Ban ";

    public NhanSu checkLogin(String tenDangNhap, String matKhau) {
        String sql = BASE_SELECT + "WHERE ns.MaSV = ? AND ns.MatKhau = ? AND ns.TrangThai = 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, tenDangNhap);
            ps.setString(2, matKhau);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapNhanSuFromResultSet(rs);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean doiMatKhau(String maSV, String matKhauCu, String matKhauMoi) {
        String sql = "UPDATE NhanSu SET MatKhau = ? WHERE MaSV = ? AND MatKhau = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, matKhauMoi);
            ps.setString(2, maSV);
            ps.setString(3, matKhauCu);

            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<NhanSu> getAllNhanSu() {
        List<NhanSu> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapNhanSuFromResultSet(rs));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<NhanSu> getNhanSuByBan(Integer idBan) {
        if (idBan == null || idBan <= 0) {
            return getAllNhanSu();
        }
        List<NhanSu> list = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE ns.ID_Ban = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idBan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapNhanSuFromResultSet(rs));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean insertNhanSu(NhanSu ns) {
        String sql = "INSERT INTO NhanSu (MaSV, MatKhau, HoTen, Khoa, Lop, SoDienThoai, TrangThai, ID_VaiTro, ID_Ban) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            String maSV = (ns.getMaSV() != null && !ns.getMaSV().isEmpty())
                    ? ns.getMaSV()
                    : ns.getTenDangNhap();

            ps.setString(1, maSV);
            ps.setString(2, (ns.getMatKhau() != null && !ns.getMatKhau().isEmpty()) ? ns.getMatKhau() : "123456");
            ps.setString(3, ns.getHoTen());
            ps.setString(4, ns.getKhoa());
            ps.setString(5, ns.getLop());
            ps.setString(6, ns.getSoDienThoai());
            ps.setBoolean(7, ns.isTrangThai());
            ps.setInt(8, ns.getIdVaiTro());

            if (ns.getIdBan() != null && ns.getIdBan() > 0) {
                ps.setInt(9, ns.getIdBan());
            } else {
                ps.setNull(9, Types.INTEGER);
            }

            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateNhanSu(NhanSu ns) {
        String sql = "UPDATE NhanSu SET HoTen = ?, Khoa = ?, Lop = ?, SoDienThoai = ?, TrangThai = ?, ID_VaiTro = ?, ID_Ban = ? " +
                     "WHERE MaSV = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            String maSV = (ns.getMaSV() != null && !ns.getMaSV().isEmpty())
                    ? ns.getMaSV()
                    : ns.getTenDangNhap();

            ps.setString(1, ns.getHoTen());
            ps.setString(2, ns.getKhoa());
            ps.setString(3, ns.getLop());
            ps.setString(4, ns.getSoDienThoai());
            ps.setBoolean(5, ns.isTrangThai());
            ps.setInt(6, ns.getIdVaiTro());

            if (ns.getIdBan() != null && ns.getIdBan() > 0) {
                ps.setInt(7, ns.getIdBan());
            } else {
                ps.setNull(7, Types.INTEGER);
            }

            ps.setString(8, maSV);

            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean toggleTrangThai(String maSV, boolean status) {
        String sql = "UPDATE NhanSu SET TrangThai = ? WHERE MaSV = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setBoolean(1, status);
            ps.setString(2, maSV);

            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean resetMatKhau(String maSV, String newPass) {
        String sql = "UPDATE NhanSu SET MatKhau = ? WHERE MaSV = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, (newPass != null && !newPass.isEmpty()) ? newPass : "123456");
            ps.setString(2, maSV);

            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public PhanQuyen getPhanQuyenByUsername(String username) {
        String sql = "SELECT * FROM PhanQuyenBanDieuHanh WHERE TenDangNhap = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    PhanQuyen pq = new PhanQuyen();
                    pq.setTenDangNhap(rs.getString("TenDangNhap"));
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
        return new PhanQuyen(username, false, false, false, false);
    }

    public boolean savePhanQuyen(PhanQuyen pq) {
        String checkSql = "SELECT COUNT(*) FROM PhanQuyenBanDieuHanh WHERE TenDangNhap = ?";
        String insertSql = "INSERT INTO PhanQuyenBanDieuHanh (TenDangNhap, QuyenDoiNgoai, QuyenSuKien, QuyenTruyenThong, QuyenXuatBaoCao) VALUES (?, ?, ?, ?, ?)";
        String updateSql = "UPDATE PhanQuyenBanDieuHanh SET QuyenDoiNgoai = ?, QuyenSuKien = ?, QuyenTruyenThong = ?, QuyenXuatBaoCao = ? WHERE TenDangNhap = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            boolean exists = false;
            try (PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
                checkPs.setString(1, pq.getTenDangNhap());
                try (ResultSet rs = checkPs.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        exists = true;
                    }
                }
            }

            if (exists) {
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setBoolean(1, pq.isQuyenDoiNgoai());
                    ps.setBoolean(2, pq.isQuyenSuKien());
                    ps.setBoolean(3, pq.isQuyenTruyenThong());
                    ps.setBoolean(4, pq.isQuyenXuatBaoCao());
                    ps.setString(5, pq.getTenDangNhap());
                    return ps.executeUpdate() > 0;
                }
            } else {
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setString(1, pq.getTenDangNhap());
                    ps.setBoolean(2, pq.isQuyenDoiNgoai());
                    ps.setBoolean(3, pq.isQuyenSuKien());
                    ps.setBoolean(4, pq.isQuyenTruyenThong());
                    ps.setBoolean(5, pq.isQuyenXuatBaoCao());
                    return ps.executeUpdate() > 0;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private NhanSu mapNhanSuFromResultSet(ResultSet rs) throws Exception {
        NhanSu ns = new NhanSu();
        String maSV = rs.getString("MaSV");
        ns.setMaSV(maSV);
        ns.setTenDangNhap(maSV);
        ns.setMatKhau(rs.getString("MatKhau"));
        ns.setHoTen(rs.getString("HoTen"));
        ns.setKhoa(rs.getString("Khoa"));
        ns.setLop(rs.getString("Lop"));
        ns.setSoDienThoai(rs.getString("SoDienThoai"));
        ns.setTrangThai(rs.getBoolean("TrangThai"));
        ns.setIdVaiTro(rs.getInt("ID_VaiTro"));

        int idBan = rs.getInt("ID_Ban");
        ns.setIdBan(rs.wasNull() ? null : idBan);

        try {
            String tenVaiTro = rs.getString("TenVaiTro");
            ns.setTenVaiTro(tenVaiTro != null ? tenVaiTro : "Thành viên");
        } catch (Exception ignored) {}

        try {
            String tenBan = rs.getString("TenBan");
            ns.setTenBan(tenBan != null ? tenBan : "Không thuộc ban");
        } catch (Exception ignored) {}

        return ns;
    }
}
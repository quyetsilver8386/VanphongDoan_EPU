package com.vanphongdoan.util;

import com.vanphongdoan.config.DatabaseConnection;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.TableModel;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ExcelExporter {

    /**
     * 1. XUẤT CHI TIẾT TỪ BẢNG JTABLE ĐANG HIỂN THỊ TRÊN GIAO DIỆN
     */
    public static void exportTableToExcel(Component parent, JTable table, String tenBaoCao, String tenFileMacDinh) {
        if (table == null || table.getRowCount() == 0) {
            JOptionPane.showMessageDialog(parent, "Không có dữ liệu trong bảng để xuất thống kê!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        File fileToSave = chooseSaveFile(parent, tenFileMacDinh);
        if (fileToSave == null) return;

        try (FileOutputStream fos = new FileOutputStream(fileToSave);
             OutputStreamWriter osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
             BufferedWriter bw = new BufferedWriter(osw)) {

            writeHeader(fos, bw, tenBaoCao);

            TableModel model = table.getModel();
            for (int col = 0; col < model.getColumnCount(); col++) {
                bw.write(escapeCsv(model.getColumnName(col)));
                if (col < model.getColumnCount() - 1) bw.write(",");
            }
            bw.newLine();

            for (int row = 0; row < model.getRowCount(); row++) {
                for (int col = 0; col < model.getColumnCount(); col++) {
                    Object val = model.getValueAt(row, col);
                    String text = (val != null) ? val.toString().replaceAll("<[^>]*>", "").trim() : "";
                    bw.write(escapeCsv(text));
                    if (col < model.getColumnCount() - 1) bw.write(",");
                }
                bw.newLine();
            }

            bw.newLine();
            bw.write("\"Tổng số bản ghi: " + model.getRowCount() + "\"");
            bw.newLine();

            askOpenFile(parent, fileToSave);
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(parent, "Lỗi khi xuất file Excel: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * 2. XUẤT BÁO CÁO THỐNG KÊ HOẠT ĐỘNG THÀNH VIÊN (7 CỘT CHUẨN)
     */
    public static void exportThongKeTongHop(Component parent) {
        List<Object[]> rows = new ArrayList<>();
        int tongCaTruc = 0;
        int tongSuKien = 0;
        int tongTruyenThong = 0;

        String sqlNhanSu = "SELECT ns.MaSV, ns.HoTen, " +
                           "CASE ns.ID_Ban " +
                           "  WHEN 1 THEN N'Ban Đối ngoại - Văn phòng' " +
                           "  WHEN 2 THEN N'Ban Tổ chức - Sự kiện' " +
                           "  WHEN 3 THEN N'Ban Truyền thông' " +
                           "  ELSE N'Ban Điều hành / Chung' END AS TenBan " +
                           "FROM NhanSu ns " +
                           "WHERE ns.ID_VaiTro IN (2, 3) " +
                           "ORDER BY ns.ID_Ban ASC, ns.MaSV ASC";

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) {
                JOptionPane.showMessageDialog(parent, "Không thể kết nối CSDL để thống kê!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlNhanSu);
                 ResultSet rs = ps.executeQuery()) {

                int stt = 1;
                while (rs.next()) {
                    String maSV = rs.getString("MaSV").trim();
                    String hoTen = rs.getString("HoTen");
                    String tenBan = rs.getString("TenBan");

                    int soCaTruc = countCaTruc(conn, maSV);
                    int soSuKien = countSuKien(conn, maSV);
                    int soTruyenThong = countTruyenThongHoanThanh(conn, maSV);

                    tongCaTruc += soCaTruc;
                    tongSuKien += soSuKien;
                    tongTruyenThong += soTruyenThong;

                    rows.add(new Object[]{
                        stt++,
                        maSV,
                        hoTen,
                        tenBan,
                        soCaTruc,
                        soSuKien,
                        soTruyenThong
                    });
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(parent, "Lỗi truy vấn dữ liệu thống kê: " + e.getMessage(), "Lỗi SQL", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (rows.isEmpty()) {
            JOptionPane.showMessageDialog(parent, "Chưa có dữ liệu thành viên để thống kê!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        File fileToSave = chooseSaveFile(parent, "ThongKe_HoatDong_VanPhongDoan");
        if (fileToSave == null) return;

        try (FileOutputStream fos = new FileOutputStream(fileToSave);
             OutputStreamWriter osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
             BufferedWriter bw = new BufferedWriter(osw)) {

            writeHeader(fos, bw, "BÁO CÁO THỐNG KÊ HOẠT ĐỘNG THÀNH VIÊN VĂN PHÒNG ĐOÀN");

            String[] headers = {
                "STT",
                "Mã SV",
                "Họ và tên",
                "Ban chuyên môn",
                "Số ca trực đã tham gia",
                "Số sự kiện đăng ký hỗ trợ",
                "Nhiệm vụ truyền thông hoàn thành"
            };

            for (int i = 0; i < headers.length; i++) {
                bw.write(escapeCsv(headers[i]));
                if (i < headers.length - 1) bw.write(",");
            }
            bw.newLine();

            for (Object[] r : rows) {
                for (int i = 0; i < r.length; i++) {
                    bw.write(escapeCsv(String.valueOf(r[i])));
                    if (i < r.length - 1) bw.write(",");
                }
                bw.newLine();
            }

            // Dòng tổng cộng khớp đúng 7 cột
            bw.newLine();
            bw.write(escapeCsv("") + ","
                   + escapeCsv("") + ","
                   + escapeCsv("TỔNG CỘNG") + ","
                   + escapeCsv("") + ","
                   + escapeCsv(String.valueOf(tongCaTruc)) + ","
                   + escapeCsv(String.valueOf(tongSuKien)) + ","
                   + escapeCsv(String.valueOf(tongTruyenThong)));
            bw.newLine();

            askOpenFile(parent, fileToSave);
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(parent, "Lỗi khi ghi file Excel: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // --- CÁC HÀM ĐẾM SỐ LIỆU CHI TIẾT ---
    private static int countCaTruc(Connection conn, String maSV) {
        String sql = "SELECT COUNT(*) FROM CaTruc WHERE LTRIM(RTRIM(MaSV)) = ? AND TrangThai IN (N'Đã phân công', N'Đã hoàn thành', N'Đã trực')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maSV);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (Exception ignored) {}
        return 0;
    }

    private static int countSuKien(Connection conn, String maSV) {
        String sql1 = "SELECT COUNT(*) FROM DangKySuKien WHERE LTRIM(RTRIM(MaSV)) = ? AND ISNULL(TrangThaiDuyet, N'') NOT IN (N'Từ chối', N'Đã hủy')";
        try (PreparedStatement ps = conn.prepareStatement(sql1)) {
            ps.setString(1, maSV);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (Exception e) {
            String sql2 = "SELECT COUNT(*) FROM DangKySuKien WHERE LTRIM(RTRIM(MaSV)) = ?";
            try (PreparedStatement ps2 = conn.prepareStatement(sql2)) {
                ps2.setString(1, maSV);
                try (ResultSet rs2 = ps2.executeQuery()) {
                    if (rs2.next()) return rs2.getInt(1);
                }
            } catch (Exception ignored) {}
        }
        return 0;
    }

    private static int countTruyenThongHoanThanh(Connection conn, String maSV) {
        String sql = "SELECT COUNT(*) FROM NhiemVuTruyenThong WHERE LTRIM(RTRIM(MaSV_DuocGiao)) = ? AND TrangThai = N'Đã hoàn thành'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maSV);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (Exception ignored) {}
        return 0;
    }

    // --- CÁC HÀM HỖ TRỢ FILE ---
    private static File chooseSaveFile(Component parent, String tenFileMacDinh) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Chọn nơi lưu file thống kê Excel");
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"));
        fileChooser.setSelectedFile(new File(tenFileMacDinh + "_" + timestamp + ".csv"));
        fileChooser.setFileFilter(new FileNameExtensionFilter("Excel CSV File (*.csv)", "csv"));

        if (fileChooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".csv")) {
                file = new File(file.getAbsolutePath() + ".csv");
            }
            return file;
        }
        return null;
    }

    private static void writeHeader(FileOutputStream fos, BufferedWriter bw, String tenBaoCao) throws IOException {
        fos.write(0xEF);
        fos.write(0xBB);
        fos.write(0xBF);

        bw.write("\"ĐOÀN TNCS HỒ CHÍ MINH - TRƯỜNG ĐẠI HỌC ĐIỆN LỰC\"");
        bw.newLine();
        bw.write("\"VĂN PHÒNG ĐOÀN TRƯỜNG\"");
        bw.newLine();
        bw.write("\"" + tenBaoCao.toUpperCase() + "\"");
        bw.newLine();
        bw.write("\"Thời gian xuất báo cáo: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")) + "\"");
        bw.newLine();
        bw.newLine();
    }

    private static void askOpenFile(Component parent, File fileToSave) throws IOException {
        int open = JOptionPane.showConfirmDialog(
                parent,
                "Xuất file Excel thống kê thành công!\nLưu tại: " + fileToSave.getAbsolutePath() + "\n\nBạn có muốn mở file bằng Excel ngay bây giờ không?",
                "Hoàn tất xuất Excel",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.INFORMATION_MESSAGE
        );
        if (open == JOptionPane.YES_OPTION && Desktop.isDesktopSupported()) {
            Desktop.getDesktop().open(fileToSave);
        }
    }

    private static String escapeCsv(String value) {
        if (value == null) return "\"\"";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
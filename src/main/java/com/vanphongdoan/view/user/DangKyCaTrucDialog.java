package com.vanphongdoan.view.user;

import com.vanphongdoan.dao.CaTrucDAO;
import com.vanphongdoan.model.CaTruc;
import com.vanphongdoan.model.NhanSu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

public class DangKyCaTrucDialog extends JDialog {
    private CaTrucDAO caTrucDAO = new CaTrucDAO();
    private NhanSu currentUser;
    private JTable tableLichTruc;
    private DefaultTableModel tableModel;

    private CaTruc[][] matrixCaTruc = new CaTruc[2][5];
    private LocalDate mondayOfWeek;
    private JLabel lblTuanHienTai;
    private DateTimeFormatter dtfFull = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public DangKyCaTrucDialog(JFrame parent, NhanSu currentUser) {
        super(parent, "LỊCH TRỰC VĂN PHÒNG ĐOÀN - ĐĂNG KÝ & XIN HỦY CA", true);
        this.currentUser = currentUser;

        // Nếu mở vào Thứ 7 hoặc Chủ Nhật, tự động lấy Thứ Hai của tuần mới kế tiếp
        LocalDate today = LocalDate.now();
        if (today.getDayOfWeek() == DayOfWeek.SATURDAY || today.getDayOfWeek() == DayOfWeek.SUNDAY) {
            this.mondayOfWeek = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        } else {
            this.mondayOfWeek = today.with(DayOfWeek.MONDAY);
        }

        setSize(1350, 610);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(12, 12));

        // --- 1. HEADER HƯỚNG DẪN & ĐIỀU HƯỚNG TUẦN ---
        JPanel pnlHeader = new JPanel(new BorderLayout(10, 8));
        pnlHeader.setBorder(new EmptyBorder(12, 18, 4, 18));

        JLabel lblHuongDan = new JLabel("<html><b>Lịch trực Văn phòng Đoàn (Thứ 2 - Thứ 6):</b> Click chọn <b>đúng 1 ô ca trực</b> rồi bấm nút để Đăng ký hoặc Gửi yêu cầu xin hủy.</html>");
        lblHuongDan.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        pnlHeader.add(lblHuongDan, BorderLayout.WEST);

        // Thanh chuyển tuần bên phải Header
        JPanel pnlNavWeek = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnTuanTruoc = new JButton("<< Tuần trước");
        lblTuanHienTai = new JLabel();
        lblTuanHienTai.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTuanHienTai.setForeground(new Color(0, 102, 204));
        JButton btnTuanSau = new JButton("Tuần tiếp >>");
        JButton btnTuanMoiNhat = new JButton("Tuần mới nhất");

        Font navFont = new Font("Segoe UI", Font.PLAIN, 12);
        btnTuanTruoc.setFont(navFont);
        btnTuanSau.setFont(navFont);
        btnTuanMoiNhat.setFont(navFont);
        btnTuanTruoc.setFocusPainted(false);
        btnTuanSau.setFocusPainted(false);
        btnTuanMoiNhat.setFocusPainted(false);

        btnTuanTruoc.addActionListener(e -> {
            mondayOfWeek = mondayOfWeek.minusWeeks(1);
            loadDataToGrid();
        });
        btnTuanSau.addActionListener(e -> {
            mondayOfWeek = mondayOfWeek.plusWeeks(1);
            loadDataToGrid();
        });
        btnTuanMoiNhat.addActionListener(e -> {
            jumpToLatestWeek();
            loadDataToGrid();
        });

        pnlNavWeek.add(btnTuanTruoc);
        pnlNavWeek.add(lblTuanHienTai);
        pnlNavWeek.add(btnTuanSau);
        pnlNavWeek.add(btnTuanMoiNhat);
        pnlHeader.add(pnlNavWeek, BorderLayout.EAST);

        add(pnlHeader, BorderLayout.NORTH);

        // --- 2. BẢNG DẠNG LƯỚI ---
        String[] cols = {"Buổi / Ca", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        tableLichTruc = new JTable(tableModel);
        tableLichTruc.setRowHeight(180);
        tableLichTruc.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        tableLichTruc.setShowGrid(true);
        tableLichTruc.setGridColor(new Color(210, 210, 210));

        tableLichTruc.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));
        tableLichTruc.getTableHeader().setBackground(new Color(230, 240, 250));
        tableLichTruc.getTableHeader().setPreferredSize(new Dimension(0, 40));

        DefaultTableCellRenderer headerRenderer = (DefaultTableCellRenderer) tableLichTruc.getTableHeader().getDefaultRenderer();
        headerRenderer.setHorizontalAlignment(JLabel.CENTER);

        tableLichTruc.setCellSelectionEnabled(true);
        tableLichTruc.setRowSelectionAllowed(false);
        tableLichTruc.setColumnSelectionAllowed(false);
        tableLichTruc.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for (int i = 0; i < cols.length; i++) {
            tableLichTruc.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        tableLichTruc.getColumnModel().getColumn(0).setPreferredWidth(130);
        tableLichTruc.getColumnModel().getColumn(0).setMaxWidth(130);

        // Tự động ưu tiên hiển thị tuần mới nhất nếu tuần hiện tại chưa có lịch trong CSDL
        autoSelectActiveWeek();
        loadDataToGrid();

        // --- 3. FOOTER NÚT BẤM ---
        JPanel pnlBottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 15));

        JButton btnXinHuy = new JButton("Gửi yêu cầu xin hủy ca");
        btnXinHuy.setBackground(new Color(204, 102, 0));
        btnXinHuy.setForeground(Color.WHITE);
        btnXinHuy.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnXinHuy.setPreferredSize(new Dimension(190, 38));
        btnXinHuy.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JButton btnDangKy = new JButton("Đăng ký Ca trực đã chọn");
        btnDangKy.setBackground(new Color(0, 102, 204));
        btnDangKy.setForeground(Color.WHITE);
        btnDangKy.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnDangKy.setPreferredSize(new Dimension(210, 38));
        btnDangKy.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Xử lý Đăng ký
        btnDangKy.addActionListener(e -> {
            int row = tableLichTruc.getSelectedRow();
            int col = tableLichTruc.getSelectedColumn();

            if (row == -1 || col <= 0) {
                JOptionPane.showMessageDialog(this, "Vui lòng click chọn chính xác 1 ô ca trực trong bảng!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }

            CaTruc targetCa = matrixCaTruc[row][col - 1];
            if (targetCa == null) {
                JOptionPane.showMessageDialog(this, "Ô này hiện chưa được khởi tạo dữ liệu trong CSDL!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }

            String cellValue = (String) tableModel.getValueAt(row, col);
            if (cellValue != null && cellValue.contains("[Đã đăng ký bởi bạn]")) {
                JOptionPane.showMessageDialog(this, "Bạn đã đăng ký ca trực này rồi!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            if (cellValue != null && cellValue.contains("BĐH")) {
                JOptionPane.showMessageDialog(this, "Ca trực này đang chờ Ban Điều Hành xử lý yêu cầu hủy!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (cellValue != null && (cellValue.contains("[Đã có người đăng ký]") || (targetCa.getMaSV() != null && !targetCa.getMaSV().trim().isEmpty()))) {
                JOptionPane.showMessageDialog(this, "Ca trực này đã có thành viên khác nhận!", "Từ chối", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (cellValue == null || !cellValue.contains("[Mở đăng ký]")) {
                JOptionPane.showMessageDialog(this, "Ca trực này hiện chưa mở hoặc đã đóng!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (caTrucDAO.dangKyCaTruc(targetCa.getIdCa(), currentUser.getMaSV(), currentUser.getHoTen())) {
                String buoiStr = (row == 0) ? "Sáng" : "Chiều";
                String thuStr = getThuString(col);
                JOptionPane.showMessageDialog(this, "Đăng ký thành công ca " + buoiStr + " (" + thuStr + ")!");
                loadDataToGrid();
            } else {
                JOptionPane.showMessageDialog(this, "Ca trực này vừa có người khác đăng ký hoặc đã đóng!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                loadDataToGrid();
            }
        });

        // Xử lý Xin hủy đăng ký
        btnXinHuy.addActionListener(e -> {
            int row = tableLichTruc.getSelectedRow();
            int col = tableLichTruc.getSelectedColumn();

            if (row == -1 || col <= 0) {
                JOptionPane.showMessageDialog(this, "Vui lòng click chọn chính xác 1 ô ca trực bạn muốn xin hủy!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }

            CaTruc targetCa = matrixCaTruc[row][col - 1];
            if (targetCa == null) {
                JOptionPane.showMessageDialog(this, "Không tìm thấy dữ liệu ca trực tương ứng!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }

            String cellValue = (String) tableModel.getValueAt(row, col);
            if (cellValue == null || !cellValue.contains("[Đã đăng ký bởi bạn]")) {
                JOptionPane.showMessageDialog(this, "Bạn chỉ có thể gửi yêu cầu xin hủy những ca do chính bạn đã đăng ký!", "Từ chối", JOptionPane.WARNING_MESSAGE);
                return;
            }

            String buoiStr = (row == 0) ? "Sáng" : "Chiều";
            String thuStr = getThuString(col);

            XinHuyCaTrucDialog dialog = new XinHuyCaTrucDialog((JFrame) getParent(), buoiStr, thuStr);
            dialog.setVisible(true);

            String lyDo = dialog.getLyDo();
            String tenAnh = dialog.getTenAnhMinhChung();

            if (lyDo != null) {
                targetCa.setTrangThai("Chờ hủy");

                String oldGhiChu = targetCa.getGhiChu() != null ? targetCa.getGhiChu() : "";
                String minhChung = (tenAnh == null || tenAnh.isEmpty()) ? "" : " | Ảnh đính kèm: " + tenAnh;
                targetCa.setGhiChu(oldGhiChu + " [Xin hủy: " + lyDo + minhChung + "]");

                if (caTrucDAO.update(targetCa)) {
                    JOptionPane.showMessageDialog(this, "Đã gửi yêu cầu xin hủy ca thành công!\nVui lòng đợi Ban Điều Hành xét duyệt.");
                    loadDataToGrid();
                } else {
                    JOptionPane.showMessageDialog(this, "Gửi yêu cầu thất bại! Vui lòng thử lại.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        pnlBottom.add(btnXinHuy);
        pnlBottom.add(btnDangKy);
        add(new JScrollPane(tableLichTruc), BorderLayout.CENTER);
        add(pnlBottom, BorderLayout.SOUTH);
    }

    private void autoSelectActiveWeek() {
        List<CaTruc> list = caTrucDAO.getAllCaTruc();
        if (list == null || list.isEmpty()) return;

        LocalDate friday = mondayOfWeek.plusDays(4);
        boolean hasDataInCurrentWeek = false;
        LocalDate maxDate = null;

        for (CaTruc ct : list) {
            if (ct.getNgayTruc() == null || ct.getNgayTruc().trim().isEmpty()) continue;
            try {
                LocalDate d = LocalDate.parse(ct.getNgayTruc().trim());
                if (!d.isBefore(mondayOfWeek) && !d.isAfter(friday)) {
                    hasDataInCurrentWeek = true;
                }
                if (maxDate == null || d.isAfter(maxDate)) {
                    maxDate = d;
                }
            } catch (Exception ignored) {}
        }

        // Nếu tuần đang chọn chưa có ca trực nào, tự động chuyển tới tuần mới nhất có dữ liệu trong CSDL
        if (!hasDataInCurrentWeek && maxDate != null) {
            this.mondayOfWeek = maxDate.with(DayOfWeek.MONDAY);
        }
    }

    private void jumpToLatestWeek() {
        List<CaTruc> list = caTrucDAO.getAllCaTruc();
        LocalDate maxDate = null;
        if (list != null) {
            for (CaTruc ct : list) {
                if (ct.getNgayTruc() == null || ct.getNgayTruc().trim().isEmpty()) continue;
                try {
                    LocalDate d = LocalDate.parse(ct.getNgayTruc().trim());
                    if (maxDate == null || d.isAfter(maxDate)) {
                        maxDate = d;
                    }
                } catch (Exception ignored) {}
            }
        }
        if (maxDate != null) {
            this.mondayOfWeek = maxDate.with(DayOfWeek.MONDAY);
        } else {
            LocalDate today = LocalDate.now();
            this.mondayOfWeek = (today.getDayOfWeek() == DayOfWeek.SATURDAY || today.getDayOfWeek() == DayOfWeek.SUNDAY)
                    ? today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                    : today.with(DayOfWeek.MONDAY);
        }
    }

    private void loadDataToGrid() {
        tableModel.setRowCount(0);
        matrixCaTruc = new CaTruc[2][5];

        LocalDate friday = mondayOfWeek.plusDays(4);
        lblTuanHienTai.setText("Tuần: " + mondayOfWeek.format(dtfFull) + " - " + friday.format(dtfFull));

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM");
        String[] newHeaders = {
            "Buổi / Ca",
            "Thứ Hai (" + mondayOfWeek.format(fmt) + ")",
            "Thứ Ba (" + mondayOfWeek.plusDays(1).format(fmt) + ")",
            "Thứ Tư (" + mondayOfWeek.plusDays(2).format(fmt) + ")",
            "Thứ Năm (" + mondayOfWeek.plusDays(3).format(fmt) + ")",
            "Thứ Sáu (" + friday.format(fmt) + ")"
        };
        tableModel.setColumnIdentifiers(newHeaders);
        tableLichTruc.getColumnModel().getColumn(0).setPreferredWidth(130);
        tableLichTruc.getColumnModel().getColumn(0).setMaxWidth(130);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for (int i = 0; i < newHeaders.length; i++) {
            tableLichTruc.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        List<CaTruc> list = caTrucDAO.getAllCaTruc();

        String[] rowSang = {
            "<html><center><font size='4' color='#003366'><b>SÁNG</b></font><br><font size='2.5' color='#555555'><i>(8h - 11h)</i></font></center></html>",
            "<html><center><font size='3.5' color='#888888'><i>Chưa mở lịch</i></font></center></html>",
            "<html><center><font size='3.5' color='#888888'><i>Chưa mở lịch</i></font></center></html>",
            "<html><center><font size='3.5' color='#888888'><i>Chưa mở lịch</i></font></center></html>",
            "<html><center><font size='3.5' color='#888888'><i>Chưa mở lịch</i></font></center></html>",
            "<html><center><font size='3.5' color='#888888'><i>Chưa mở lịch</i></font></center></html>"
        };

        String[] rowChieu = {
            "<html><center><font size='4' color='#993300'><b>CHIỀU</b></font><br><font size='2.5' color='#555555'><i>(14h - 17h)</i></font></center></html>",
            "<html><center><font size='3.5' color='#888888'><i>Chưa mở lịch</i></font></center></html>",
            "<html><center><font size='3.5' color='#888888'><i>Chưa mở lịch</i></font></center></html>",
            "<html><center><font size='3.5' color='#888888'><i>Chưa mở lịch</i></font></center></html>",
            "<html><center><font size='3.5' color='#888888'><i>Chưa mở lịch</i></font></center></html>",
            "<html><center><font size='3.5' color='#888888'><i>Chưa mở lịch</i></font></center></html>"
        };

        if (list != null) {
            for (CaTruc ct : list) {
                if (ct.getNgayTruc() == null || ct.getNgayTruc().trim().isEmpty()) continue;
                try {
                    LocalDate ngayCa = LocalDate.parse(ct.getNgayTruc().trim());
                    if (!ngayCa.isBefore(mondayOfWeek) && !ngayCa.isAfter(friday)) {
                        int colIndex = ngayCa.getDayOfWeek().getValue();
                        int rowIndex = (ct.getBuoiTruc() != null && ct.getBuoiTruc().equalsIgnoreCase("Sáng")) ? 0 : 1;
                        matrixCaTruc[rowIndex][colIndex - 1] = ct;

                        String cellText = formatCellContent(ct);
                        if (rowIndex == 0) rowSang[colIndex] = cellText;
                        else rowChieu[colIndex] = cellText;
                    }
                } catch (Exception ignored) {}
            }
        }

        tableModel.addRow(rowSang);
        tableModel.addRow(rowChieu);
    }

    private String formatCellContent(CaTruc ct) {
        String trangThai = ct.getTrangThai() != null ? ct.getTrangThai().trim() : "";
        String maSVNhan = ct.getMaSV() != null ? ct.getMaSV().trim() : "";
        String hoTenNhan = ct.getHoTen() != null ? ct.getHoTen().trim() : "";

        if (hoTenNhan.contains("(")) {
            hoTenNhan = hoTenNhan.substring(0, hoTenNhan.indexOf("(")).trim();
        }

        if ("Chờ hủy".equalsIgnoreCase(trangThai) && maSVNhan.equalsIgnoreCase(currentUser.getMaSV().trim())) {
            return "<html><center><font size='4' color='#cc6600'><b>[Đang chờ<br>BĐH&nbsp;duyệt&nbsp;hủy]</b></font><br><br>"
                 + "<font size='3' color='#333333'>" + hoTenNhan + "</font></center></html>";
        } else if (!maSVNhan.isEmpty() && maSVNhan.equalsIgnoreCase(currentUser.getMaSV().trim())) {
            return "<html><center><font size='4' color='#008000'><b>[Đã đăng ký bởi bạn]</b></font><br><br>"
                 + "<font size='3' color='#333333'>" + hoTenNhan + "</font></center></html>";
        } else if ("Đã phân công".equalsIgnoreCase(trangThai) || !maSVNhan.isEmpty()) {
            return "<html><center><font size='4' color='#cc0000'><b>[Đã có người đăng ký]</b></font><br><br>"
                 + "<font size='3' color='#333333'>" + hoTenNhan + "</font></center></html>";
        } else if ("Mở đăng ký".equalsIgnoreCase(trangThai)) {
            return "<html><center><font size='4' color='#0044cc'><b>[Mở đăng ký]</b></font></center></html>";
        } else {
            String nhanHienThi = trangThai.isEmpty() ? "Đã đóng" : trangThai;
            return "<html><center><font size='4' color='#666666'><b>[" + nhanHienThi + "]</b></font><br>"
                 + "<font size='2.5' color='#888888'><i>(Ngừng nhận đăng ký)</i></font></center></html>";
        }
    }

    private String getThuString(int col) {
        switch (col) {
            case 1: return "Thứ 2";
            case 2: return "Thứ 3";
            case 3: return "Thứ 4";
            case 4: return "Thứ 5";
            case 5: return "Thứ 6";
            default: return "";
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            JFrame dummyFrame = new JFrame();
            NhanSu dummyUser = new NhanSu();
            dummyUser.setMaSV("TV01");
            dummyUser.setHoTen("Trần Thị B");

            DangKyCaTrucDialog dialog = new DangKyCaTrucDialog(dummyFrame, dummyUser);
            dialog.setVisible(true);
            System.exit(0);
        });
    }
}
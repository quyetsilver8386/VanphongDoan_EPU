package com.vanphongdoan.view.user;

import com.vanphongdoan.dao.TruyenThongDAO;
import com.vanphongdoan.model.NhanSu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class NhiemVuTruyenThongDialog extends JDialog {

    private NhanSu currentUser;
    private TruyenThongDAO truyenThongDAO = new TruyenThongDAO();

    // Bảng trái: Nhiệm vụ mới được phân công
    private JTable tblMoi;
    private DefaultTableModel modelMoi;
    private JButton btnLamMoi;
    private JButton btnXacNhanNhan;

    // Bảng phải: Nhiệm vụ hiện tại & tiến độ thực hiện
    private JTable tblHienTai;
    private DefaultTableModel modelHienTai;
    private JButton btnCapNhatTienDo;

    private static final DateTimeFormatter UI_DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter SQL_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public NhiemVuTruyenThongDialog(Frame parent, NhanSu user) {
        super(parent, "NHIỆM VỤ TRUYỀN THÔNG ĐƯỢC GIAO", true);
        this.currentUser = user;
        initComponents();
        loadData();
    }

    public NhiemVuTruyenThongDialog(NhanSu user) {
        this((Frame) null, user);
    }

    private void initComponents() {
        setSize(1140, 620);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        // 1. Thanh hướng dẫn phía trên (giữ phong cách chuẩn của Dialog)
        JPanel pnlTop = new JPanel(new BorderLayout(0, 4));
        pnlTop.setBorder(new EmptyBorder(12, 14, 2, 14));

        String tenNV = (currentUser != null && currentUser.getHoTen() != null)
                ? currentUser.getHoTen() : "Thành viên";
        JLabel lblHeader = new JLabel("Danh sách nhiệm vụ truyền thông của: " + tenNV);
        lblHeader.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblHeader.setForeground(new Color(15, 23, 42));

        JLabel lblHuongDan = new JLabel("Hướng dẫn: Chọn nhiệm vụ mới ở bảng bên trái để Xác nhận tiếp nhận, sau đó theo dõi và Cập nhật tiến độ ở bảng bên phải.");
        lblHuongDan.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblHuongDan.setForeground(new Color(71, 85, 105));

        pnlTop.add(lblHeader, BorderLayout.NORTH);
        pnlTop.add(lblHuongDan, BorderLayout.SOUTH);
        add(pnlTop, BorderLayout.NORTH);

        // 2. Khu vực chính chia 2 bảng trái - phải
        JPanel pnlMain = new JPanel(new GridLayout(1, 2, 14, 0));
        pnlMain.setBorder(new EmptyBorder(4, 14, 14, 14));

        pnlMain.add(createLeftPanel());
        pnlMain.add(createRightPanel());

        add(pnlMain, BorderLayout.CENTER);
    }

    // ==================== BẢNG BÊN TRÁI: NHIỆM VỤ MỚI ĐƯỢC PHÂN CÔNG ====================
    private JPanel createLeftPanel() {
        JPanel pnlLeft = new JPanel(new BorderLayout(0, 8));
        pnlLeft.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "NHIỆM VỤ MỚI ĐƯỢC PHÂN CÔNG",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12),
                new Color(194, 65, 12)
        ));

        String[] colsMoi = {"Mã", "Tên nhiệm vụ / Ấn phẩm", "Hạn chót", "Trạng thái", "Ghi chú"};
        modelMoi = new DefaultTableModel(colsMoi, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblMoi = new JTable(modelMoi);
        styleTable(tblMoi);

        tblMoi.getColumnModel().getColumn(0).setMaxWidth(50);
        tblMoi.getColumnModel().getColumn(1).setPreferredWidth(155);
        tblMoi.getColumnModel().getColumn(2).setPreferredWidth(90);
        tblMoi.getColumnModel().getColumn(3).setPreferredWidth(135);
        tblMoi.getColumnModel().getColumn(4).setPreferredWidth(115);

        // Renderer tô màu cam chữ cho nhiệm vụ mới chờ tiếp nhận
        tblMoi.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                c.setHorizontalAlignment((column == 0 || column == 2 || column == 3) ? SwingConstants.CENTER : SwingConstants.LEFT);
                if (!isSelected) {
                    c.setForeground(new Color(194, 65, 12));
                    c.setFont(new Font("Segoe UI", (column == 0 || column == 3) ? Font.BOLD : Font.PLAIN, 12));
                }
                return c;
            }
        });

        JScrollPane scrollMoi = new JScrollPane(tblMoi);
        scrollMoi.setBorder(new EmptyBorder(4, 8, 0, 8));
        pnlLeft.add(scrollMoi, BorderLayout.CENTER);

        // Thanh nút bên dưới bảng trái
        JPanel pnlBtnLeft = new JPanel(new BorderLayout());
        pnlBtnLeft.setBorder(new EmptyBorder(4, 8, 8, 8));

        btnLamMoi = new JButton("Làm mới");
        btnLamMoi.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnLamMoi.setPreferredSize(new Dimension(95, 34));
        btnLamMoi.setFocusPainted(false);

        btnXacNhanNhan = new JButton("Xác nhận tiếp nhận");
        btnXacNhanNhan.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnXacNhanNhan.setBackground(new Color(0, 102, 204));
        btnXacNhanNhan.setForeground(Color.WHITE);
        btnXacNhanNhan.setPreferredSize(new Dimension(165, 34));
        btnXacNhanNhan.setFocusPainted(false);

        pnlBtnLeft.add(btnLamMoi, BorderLayout.WEST);
        pnlBtnLeft.add(btnXacNhanNhan, BorderLayout.EAST);
        pnlLeft.add(pnlBtnLeft, BorderLayout.SOUTH);

        btnLamMoi.addActionListener(e -> loadData());
        btnXacNhanNhan.addActionListener(e -> xuLyXacNhanTiepNhan());

        return pnlLeft;
    }

    // ==================== BẢNG BÊN PHẢI: NHIỆM VỤ HIỆN TẠI & TIẾN ĐỘ ====================
    private JPanel createRightPanel() {
        JPanel pnlRight = new JPanel(new BorderLayout(0, 8));
        pnlRight.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "NHIỆM VỤ HIỆN TẠI & TIẾN ĐỘ THỰC HIỆN",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12),
                new Color(22, 128, 61)
        ));

        String[] colsHT = {"Mã", "Tên nhiệm vụ đang phụ trách", "Hạn chót", "Tiến độ", "Ghi chú / Link nộp bài"};
        modelHienTai = new DefaultTableModel(colsHT, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblHienTai = new JTable(modelHienTai);
        styleTable(tblHienTai);

        tblHienTai.getColumnModel().getColumn(0).setMaxWidth(50);
        tblHienTai.getColumnModel().getColumn(1).setPreferredWidth(155);
        tblHienTai.getColumnModel().getColumn(2).setPreferredWidth(90);
        tblHienTai.getColumnModel().getColumn(3).setPreferredWidth(140);
        tblHienTai.getColumnModel().getColumn(4).setPreferredWidth(120);

        // Renderer phân màu theo tiến độ (Xanh biển: Đang làm, Cam: Đang chờ, Xanh lá: Hoàn thành)
        tblHienTai.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                c.setHorizontalAlignment((column == 0 || column == 2 || column == 3) ? SwingConstants.CENTER : SwingConstants.LEFT);

                if (!isSelected) {
                    String tienDo = String.valueOf(table.getValueAt(row, 3)).toLowerCase();
                    if (tienDo.contains("hoàn thành")) {
                        c.setForeground(new Color(22, 128, 61));
                    } else if (tienDo.contains("chờ")) {
                        c.setForeground(new Color(180, 83, 9));
                    } else {
                        c.setForeground(new Color(0, 102, 204));
                    }
                    c.setFont(new Font("Segoe UI", (column == 0 || column == 3) ? Font.BOLD : Font.PLAIN, 12));
                }
                return c;
            }
        });

        JScrollPane scrollHT = new JScrollPane(tblHienTai);
        scrollHT.setBorder(new EmptyBorder(4, 8, 0, 8));
        pnlRight.add(scrollHT, BorderLayout.CENTER);

        // Thanh nút bên dưới bảng phải
        JPanel pnlBtnRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlBtnRight.setBorder(new EmptyBorder(4, 8, 8, 8));

        btnCapNhatTienDo = new JButton("Cập nhật tiến độ");
        btnCapNhatTienDo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnCapNhatTienDo.setBackground(new Color(25, 135, 84));
        btnCapNhatTienDo.setForeground(Color.WHITE);
        btnCapNhatTienDo.setPreferredSize(new Dimension(165, 34));
        btnCapNhatTienDo.setFocusPainted(false);

        pnlBtnRight.add(btnCapNhatTienDo);
        pnlRight.add(pnlBtnRight, BorderLayout.SOUTH);

        btnCapNhatTienDo.addActionListener(e -> xuLyCapNhatTienDo());

        return pnlRight;
    }

    private void styleTable(JTable tbl) {
        tbl.setRowHeight(34);
        tbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tbl.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tbl.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tbl.getTableHeader().setPreferredSize(new Dimension(0, 34));
        tbl.getTableHeader().setReorderingAllowed(false);
    }

    private String toUiDateString(String dbDate) {
        if (dbDate == null || dbDate.trim().isEmpty() || "Không thời hạn".equalsIgnoreCase(dbDate.trim())) {
            return "Không thời hạn";
        }
        String s = dbDate.trim().replace('/', '-');
        if (s.length() >= 10) s = s.substring(0, 10);
        try {
            return LocalDate.parse(s, SQL_DATE_FMT).format(UI_DATE_FMT);
        } catch (Exception e) {
            return dbDate;
        }
    }

    private String formatTrangThaiMoi(String tt) {
        return "<html><center>Mới phân công<br><span style='font-size:10px;'>(Chờ tiếp nhận)</span></center></html>";
    }

    private String formatTrangThaiHienTai(String tt) {
        if (tt == null) return "";
        String lower = tt.trim().toLowerCase();
        if (lower.contains("hoàn thành")) {
            return "<html><center>Đã hoàn thành<br><span style='font-size:10px;'>(Hoàn tất 100%)</span></center></html>";
        } else if (lower.contains("chờ")) {
            return "<html><center>Đang chờ<br><span style='font-size:10px;'>(Chờ phản hồi)</span></center></html>";
        }
        return "<html><center>Đang làm<br><span style='font-size:10px;'>(Đang triển khai)</span></center></html>";
    }

    private void loadData() {
        modelMoi.setRowCount(0);
        modelHienTai.setRowCount(0);

        if (currentUser == null) return;

        List<Object[]> list = truyenThongDAO.getByMember(
                currentUser.getMaSV(),
                currentUser.getTenDangNhap(),
                currentUser.getHoTen()
        );

        for (Object[] r : list) {
            int id = Integer.parseInt(String.valueOf(r[0]));
            String tenNV = String.valueOf(r[1]);
            String hanChot = toUiDateString(String.valueOf(r[2]));
            String trangThai = String.valueOf(r[3]);
            String ghiChu = r[4] != null ? String.valueOf(r[4]) : "";

            if (trangThai.trim().equalsIgnoreCase("Mới phân công")) {
                modelMoi.addRow(new Object[]{id, tenNV, hanChot, formatTrangThaiMoi(trangThai), ghiChu});
            } else {
                modelHienTai.addRow(new Object[]{id, tenNV, hanChot, formatTrangThaiHienTai(trangThai), ghiChu});
            }
        }
    }

    // ==================== XỬ LÝ XÁC NHẬN TIẾP NHẬN (BẢNG TRÁI -> BẢNG PHẢI) ====================
    private void xuLyXacNhanTiepNhan() {
        int row = tblMoi.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn một nhiệm vụ mới ở bảng bên trái để tiếp nhận!",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int idNhiemVu = Integer.parseInt(String.valueOf(modelMoi.getValueAt(row, 0)));
        String tenNV = String.valueOf(modelMoi.getValueAt(row, 1));

        int confirm = JOptionPane.showConfirmDialog(this,
                "Bạn xác nhận tiếp nhận nhiệm vụ \"" + tenNV + "\" và chuyển sang trạng thái Đang làm?",
                "Xác nhận tiếp nhận nhiệm vụ",
                JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            if (truyenThongDAO.updateStatus(idNhiemVu, "Đang làm")) {
                JOptionPane.showMessageDialog(this, "Đã tiếp nhận nhiệm vụ thành công!");
                loadData();
            } else {
                JOptionPane.showMessageDialog(this, "Cập nhật trạng thái thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // ==================== XỬ LÝ CẬP NHẬT TIẾN ĐỘ & LINK NỘP BÀI (BẢNG PHẢI) ====================
    private void xuLyCapNhatTienDo() {
        int row = tblHienTai.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn một nhiệm vụ ở bảng bên phải để cập nhật tiến độ!",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int idNhiemVu = Integer.parseInt(String.valueOf(modelHienTai.getValueAt(row, 0)));
        String tenNV = String.valueOf(modelHienTai.getValueAt(row, 1));
        String tienDoHtml = String.valueOf(modelHienTai.getValueAt(row, 3));
        String ghiChuHienTai = String.valueOf(modelHienTai.getValueAt(row, 4));

        JComboBox<String> cbTienDo = new JComboBox<>(new String[]{"Đang làm", "Đang chờ", "Đã hoàn thành"});
        if (tienDoHtml.contains("Đã hoàn thành")) {
            cbTienDo.setSelectedItem("Đã hoàn thành");
        } else if (tienDoHtml.contains("Đang chờ")) {
            cbTienDo.setSelectedItem("Đang chờ");
        } else {
            cbTienDo.setSelectedItem("Đang làm");
        }

        JTextField txtLinkNopBai = new JTextField(ghiChuHienTai, 26);

        JPanel pnlForm = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        pnlForm.add(new JLabel("Nhiệm vụ:"), gbc);
        gbc.gridx = 1;
        JLabel lblTen = new JLabel("<html><b>" + tenNV + "</b></html>");
        pnlForm.add(lblTen, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        pnlForm.add(new JLabel("Trạng thái tiến độ:"), gbc);
        gbc.gridx = 1;
        pnlForm.add(cbTienDo, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        pnlForm.add(new JLabel("Ghi chú / Link nộp bài:"), gbc);
        gbc.gridx = 1;
        pnlForm.add(txtLinkNopBai, gbc);

        int res = JOptionPane.showConfirmDialog(this, pnlForm,
                "Cập nhật tiến độ thực hiện", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (res == JOptionPane.OK_OPTION) {
            String trangThaiMoi = String.valueOf(cbTienDo.getSelectedItem());
            String ghiChuMoi = txtLinkNopBai.getText().trim();

            if (truyenThongDAO.updateProgress(idNhiemVu, trangThaiMoi, ghiChuMoi)) {
                JOptionPane.showMessageDialog(this, "Đã cập nhật tiến độ nhiệm vụ thành công!");
                loadData();
            } else {
                JOptionPane.showMessageDialog(this, "Cập nhật thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
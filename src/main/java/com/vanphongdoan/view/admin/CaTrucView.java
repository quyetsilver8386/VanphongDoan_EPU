package com.vanphongdoan.view.admin;

import com.vanphongdoan.dao.CaTrucDAO;
import com.vanphongdoan.dao.NhanSuDAO;
import com.vanphongdoan.model.CaTruc;
import com.vanphongdoan.model.NhanSu;
import com.vanphongdoan.model.PhanQuyen;
import com.vanphongdoan.util.ExcelExporter;
import com.vanphongdoan.view.LoginView;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CaTrucView extends JFrame {

    private NhanSu currentUser;
    private CaTrucDAO caTrucDAO = new CaTrucDAO();
    private NhanSuDAO nhanSuDAO = new NhanSuDAO();

    // Quản lý tuần
    private LocalDate mondayOfWeek;
    private JLabel lblTuanHienTai;
    private DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // Ma trận thời khóa biểu
    private JTable timetable;
    private DefaultTableModel timetableModel;
    private Map<String, CaTruc> caTrucMap = new HashMap<>();

    // Form tác nghiệp bên trái
    private JLabel lblNgayChon;
    private JLabel lblCaChon;
    private JLabel lblTrangThaiHienTai;
    private JLabel lblLyDoHuy;
    private JComboBox<String> cbChonNhanSu;
    private JButton btnPhanCong;
    private JButton btnHuyPhanCong;
    private JButton btnDongMoCa;
    private JButton btnTaoLichTuan;

    private CaTruc selectedCaTruc = null;
    private int selectedRow = -1;
    private int selectedCol = -1;

    // Menu Bar
    private JMenuItem menuNhanSu;
    private JMenuItem menuCaTruc;
    private JMenuItem menuSuKien;
    private JMenuItem menuTruyenThong;
    private JMenuItem menuXuatThongKe;

    // Bảng màu chuẩn theo phong cách mẫu
    private static final Color COLOR_HEADER_BG  = new Color(234, 238, 244);
    private static final Color COLOR_COL_BUOI   = new Color(248, 250, 252);
    private static final Color COLOR_MO_DANG_KY = new Color(238, 248, 241); // Xanh lá nhạt
    private static final Color COLOR_DA_TRUC    = new Color(232, 243, 255); // Xanh biển nhạt
    private static final Color COLOR_XIN_HUY    = new Color(253, 235, 200); // Vàng cam nhạt
    private static final Color COLOR_DA_DONG    = new Color(241, 245, 249); // Xám nhạt
    private static final Color COLOR_SELECT_BRD = new Color(0, 102, 204);   // Viền xanh khi chọn ô

    public CaTrucView() {
        this(null);
    }

    public CaTrucView(NhanSu user) {
        this.currentUser = user;
        this.mondayOfWeek = LocalDate.now().with(DayOfWeek.MONDAY);

        initComponents();
        loadNhanSuToComboBox();
        loadDataToTimetable();
    }

    private void initComponents() {
        setTitle("QUẢN LÝ CA TRỰC VĂN PHÒNG ĐOÀN - EPU");
        setSize(1240, 740);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        setJMenuBar(createMenuBar());

        // 1. Header
        JPanel panelHeader = new JPanel(new BorderLayout());
        panelHeader.setBackground(new Color(0, 102, 204));
        panelHeader.setBorder(new EmptyBorder(12, 20, 12, 20));

        JLabel lblTitle = new JLabel("QUẢN TRỊ LỊCH TRỰC VĂN PHÒNG ĐOÀN THEO TUẦN");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTitle.setForeground(Color.WHITE);

        String hoTenUser = (currentUser != null && currentUser.getHoTen() != null)
                ? currentUser.getHoTen() : "Quản trị viên Văn phòng";
        JLabel lblUser = new JLabel("Xin chào: " + hoTenUser);
        lblUser.setFont(new Font("Segoe UI", Font.ITALIC, 13));
        lblUser.setForeground(Color.WHITE);

        panelHeader.add(lblTitle, BorderLayout.WEST);
        panelHeader.add(lblUser, BorderLayout.EAST);
        add(panelHeader, BorderLayout.NORTH);

        // 2. Container Panel chính
        JPanel panelMain = new JPanel(new BorderLayout(14, 10));
        panelMain.setBorder(new EmptyBorder(4, 12, 12, 12));

        panelMain.add(createWestPanel(), BorderLayout.WEST);
        panelMain.add(createCenterPanel(), BorderLayout.CENTER);

        add(panelMain, BorderLayout.CENTER);
    }

    // Panel Tác nghiệp bên trái (giữ phong cách gốc)
    private JPanel createWestPanel() {
        JPanel pnlWest = new JPanel(new BorderLayout(0, 10));
        pnlWest.setPreferredSize(new Dimension(300, 0));
        pnlWest.setBackground(new Color(248, 250, 252));
        pnlWest.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(190, 200, 210)),
                "Tác nghiệp & Phân công ca trực",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 13),
                new Color(30, 50, 80)
        ));

        JPanel pnlContent = new JPanel();
        pnlContent.setLayout(new BoxLayout(pnlContent, BoxLayout.Y_AXIS));
        pnlContent.setOpaque(false);
        pnlContent.setBorder(new EmptyBorder(14, 14, 14, 14));

        lblNgayChon = new JLabel("Ngày trực: (Chưa chọn)");
        lblCaChon = new JLabel("Buổi trực: (Chưa chọn)");
        lblTrangThaiHienTai = new JLabel("Trạng thái: --");
        lblLyDoHuy = new JLabel("");

        lblNgayChon.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblCaChon.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTrangThaiHienTai.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblTrangThaiHienTai.setForeground(new Color(80, 90, 100));

        lblLyDoHuy.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblLyDoHuy.setForeground(new Color(194, 65, 12));
        lblLyDoHuy.setVisible(false);

        JLabel lblChonNS = new JLabel("Chọn nhân sự phân công:");
        lblChonNS.setFont(new Font("Segoe UI", Font.BOLD, 12));

        cbChonNhanSu = new JComboBox<>();
        cbChonNhanSu.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cbChonNhanSu.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        btnPhanCong = new JButton("Phân công nhân sự");
        btnHuyPhanCong = new JButton("Hủy phân công ca này");
        btnDongMoCa = new JButton("Đóng / Mở ca trực");

        Font btnFont = new Font("Segoe UI", Font.BOLD, 12);
        Dimension btnSize = new Dimension(Integer.MAX_VALUE, 36);

        JButton[] actionBtns = {btnPhanCong, btnHuyPhanCong, btnDongMoCa};
        for (JButton btn : actionBtns) {
            btn.setFont(btnFont);
            btn.setMaximumSize(btnSize);
            btn.setAlignmentX(Component.LEFT_ALIGNMENT);
            btn.setFocusPainted(false);
            btn.setEnabled(false);
        }

        lblNgayChon.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblCaChon.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblTrangThaiHienTai.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblLyDoHuy.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblChonNS.setAlignmentX(Component.LEFT_ALIGNMENT);
        cbChonNhanSu.setAlignmentX(Component.LEFT_ALIGNMENT);

        pnlContent.add(lblNgayChon);
        pnlContent.add(Box.createVerticalStrut(10));
        pnlContent.add(lblCaChon);
        pnlContent.add(Box.createVerticalStrut(10));
        pnlContent.add(lblTrangThaiHienTai);
        pnlContent.add(Box.createVerticalStrut(6));
        pnlContent.add(lblLyDoHuy);
        pnlContent.add(Box.createVerticalStrut(18));
        pnlContent.add(lblChonNS);
        pnlContent.add(Box.createVerticalStrut(6));
        pnlContent.add(cbChonNhanSu);
        pnlContent.add(Box.createVerticalStrut(20));
        pnlContent.add(btnPhanCong);
        pnlContent.add(Box.createVerticalStrut(10));
        pnlContent.add(btnHuyPhanCong);
        pnlContent.add(Box.createVerticalStrut(10));
        pnlContent.add(btnDongMoCa);

        pnlWest.add(pnlContent, BorderLayout.NORTH);

        // Nút Khởi tạo 10 ca đặt sát đáy (giữ phong cách gốc)
        JPanel pnlBottomBtn = new JPanel(new BorderLayout());
        pnlBottomBtn.setOpaque(false);
        pnlBottomBtn.setBorder(new EmptyBorder(0, 14, 14, 14));

        btnTaoLichTuan = new JButton("Khởi tạo 10 ca trực cho tuần này");
        btnTaoLichTuan.setPreferredSize(new Dimension(0, 40));
        btnTaoLichTuan.setBackground(new Color(40, 167, 69));
        btnTaoLichTuan.setForeground(Color.WHITE);
        btnTaoLichTuan.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnTaoLichTuan.setFocusPainted(false);
        pnlBottomBtn.add(btnTaoLichTuan, BorderLayout.CENTER);

        pnlWest.add(pnlBottomBtn, BorderLayout.SOUTH);

        // Sự kiện nút bấm
        btnPhanCong.addActionListener(e -> xuLyPhanCong());
        btnHuyPhanCong.addActionListener(e -> xuLyHuyHoacDuyetHuyCa());
        btnDongMoCa.addActionListener(e -> xuLyDongMoCa());
        btnTaoLichTuan.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Bạn có muốn khởi tạo tự động 10 ca trực (Sáng/Chiều từ Thứ 2 đến Thứ 6) cho tuần này?",
                    "Xác nhận tạo lịch tuần",
                    JOptionPane.YES_NO_OPTION
            );
            if (confirm == JOptionPane.YES_OPTION) {
                if (caTrucDAO.khoiTaoLichTuan(mondayOfWeek)) {
                    loadDataToTimetable();
                    JOptionPane.showMessageDialog(this, "Đã khởi tạo thành công 10 ca trực cho tuần!");
                } else {
                    JOptionPane.showMessageDialog(this, "Khởi tạo lịch trực thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        return pnlWest;
    }

    // Panel Bảng lịch trực bên phải (theo phong cách ảnh mẫu)
    private JPanel createCenterPanel() {
        JPanel panelCenter = new JPanel(new BorderLayout(0, 8));

        // Thanh điều hướng tuần
        JPanel pnlNav = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 6));
        JButton btnTuanTruoc = new JButton("<< Tuần trước");
        JButton btnTuanSau = new JButton("Tuần tiếp >>");
        JButton btnHienTai = new JButton("Tuần hiện tại");

        Font navFont = new Font("Segoe UI", Font.PLAIN, 12);
        btnTuanTruoc.setFont(navFont);
        btnTuanSau.setFont(navFont);
        btnHienTai.setFont(navFont);
        btnTuanTruoc.setFocusPainted(false);
        btnTuanSau.setFocusPainted(false);
        btnHienTai.setFocusPainted(false);

        lblTuanHienTai = new JLabel();
        lblTuanHienTai.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTuanHienTai.setForeground(new Color(0, 102, 204));
        lblTuanHienTai.setBorder(new EmptyBorder(0, 10, 0, 10));

        pnlNav.add(btnTuanTruoc);
        pnlNav.add(lblTuanHienTai);
        pnlNav.add(btnTuanSau);
        pnlNav.add(btnHienTai);
        panelCenter.add(pnlNav, BorderLayout.NORTH);

        // Khởi tạo bảng ma trận
        timetableModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        timetable = new JTable(timetableModel);

        timetable.setRowHeight(230);
        timetable.setShowGrid(true);
        timetable.setGridColor(new Color(222, 228, 236));
        timetable.setIntercellSpacing(new Dimension(1, 1));
        timetable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        timetable.setCellSelectionEnabled(true);
        timetable.getTableHeader().setReorderingAllowed(false);

        // Header phẳng, căn trái có đệm trong đúng mẫu
        timetable.getTableHeader().setPreferredSize(new Dimension(0, 40));
        timetable.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setOpaque(true);
                lbl.setBackground(COLOR_HEADER_BG);
                lbl.setForeground(new Color(30, 41, 59));
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
                lbl.setHorizontalAlignment(SwingConstants.LEFT);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 1, new Color(214, 222, 232)),
                        new EmptyBorder(0, 12, 0, 8)
                ));
                return lbl;
            }
        });

        // Renderer từng ô theo trạng thái màu nền pastel + viền xanh chọn ô
        timetable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                c.setOpaque(true);
                c.setHorizontalAlignment(SwingConstants.CENTER);
                c.setVerticalAlignment(SwingConstants.CENTER);

                if (column == 0) {
                    c.setBackground(COLOR_COL_BUOI);
                    c.setBorder(new EmptyBorder(8, 6, 8, 6));
                } else {
                    CaTruc ca = caTrucMap.get(row + "_" + column);
                    if (isChoDuyetHuy(ca)) {
                        c.setBackground(COLOR_XIN_HUY);
                    } else if (ca != null && ca.getMaSV() != null && !ca.getMaSV().trim().isEmpty()) {
                        c.setBackground(COLOR_DA_TRUC);
                    } else if (ca != null && "Không trực".equalsIgnoreCase(ca.getTrangThai())) {
                        c.setBackground(COLOR_DA_DONG);
                    } else {
                        c.setBackground(COLOR_MO_DANG_KY);
                    }

                    if (isSelected) {
                        c.setBorder(BorderFactory.createCompoundBorder(
                                BorderFactory.createLineBorder(COLOR_SELECT_BRD, 2),
                                new EmptyBorder(6, 3, 6, 3)
                        ));
                    } else {
                        c.setBorder(new EmptyBorder(8, 5, 8, 5));
                    }
                }
                return c;
            }
        });

        JScrollPane scrollTable = new JScrollPane(timetable);
        scrollTable.getViewport().setBackground(Color.WHITE);
        scrollTable.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(new Color(190, 200, 210)),
                        "Lịch trực Văn phòng Đoàn (Thứ 2 - Thứ 6): Click chọn 1 ô ca trực để Thao tác / Phân công",
                        TitledBorder.LEFT,
                        TitledBorder.TOP,
                        new Font("Segoe UI", Font.BOLD, 13),
                        new Color(30, 50, 80)
                ),
                BorderFactory.createEmptyBorder(4, 4, 4, 4)
        ));

        scrollTable.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int viewportHeight = scrollTable.getViewport().getHeight();
                if (viewportHeight > 120 && timetable.getRowCount() > 0) {
                    timetable.setRowHeight(viewportHeight / timetable.getRowCount());
                }
            }
        });

        panelCenter.add(scrollTable, BorderLayout.CENTER);

        // Thanh chú thích màu khớp bảng
        JPanel pnlLegend = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 4));
        pnlLegend.setOpaque(false);
        pnlLegend.add(createLegendItem(COLOR_MO_DANG_KY, "Mở đăng ký"));
        pnlLegend.add(createLegendItem(COLOR_DA_TRUC, "Đã phân công"));
        pnlLegend.add(createLegendItem(COLOR_XIN_HUY, "Xin hủy ca"));
        pnlLegend.add(createLegendItem(COLOR_DA_DONG, "Đã đóng ca"));
        panelCenter.add(pnlLegend, BorderLayout.SOUTH);

        // Sự kiện đổi tuần
        btnTuanTruoc.addActionListener(e -> {
            mondayOfWeek = mondayOfWeek.minusWeeks(1);
            loadDataToTimetable();
        });
        btnTuanSau.addActionListener(e -> {
            mondayOfWeek = mondayOfWeek.plusWeeks(1);
            loadDataToTimetable();
        });
        btnHienTai.addActionListener(e -> {
            mondayOfWeek = LocalDate.now().with(DayOfWeek.MONDAY);
            loadDataToTimetable();
        });

        // Click ô
        timetable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                selectedRow = timetable.getSelectedRow();
                selectedCol = timetable.getSelectedColumn();
                hienThiChiTietCaDuocChon();
            }
        });

        return panelCenter;
    }

    private JPanel createLegendItem(Color boxColor, String label) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        item.setOpaque(false);

        JPanel colorBox = new JPanel();
        colorBox.setPreferredSize(new Dimension(14, 14));
        colorBox.setBackground(boxColor);
        colorBox.setBorder(BorderFactory.createLineBorder(new Color(176, 186, 198), 1));

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(new Color(71, 85, 105));

        item.add(colorBox);
        item.add(lbl);
        return item;
    }

    private void loadNhanSuToComboBox() {
        cbChonNhanSu.removeAllItems();
        List<NhanSu> list = nhanSuDAO.getAllThanhVien();
        for (NhanSu ns : list) {
            cbChonNhanSu.addItem(ns.getMaSV() + " - " + ns.getHoTen());
        }
    }

    private void loadDataToTimetable() {
        LocalDate fridayOfWeek = mondayOfWeek.plusDays(4);
        lblTuanHienTai.setText("Tuần: " + mondayOfWeek.format(dtf) + "  đến  " + fridayOfWeek.format(dtf));

        String[] headers = {
                "Buổi / Ca",
                "Thứ Hai",
                "Thứ Ba",
                "Thứ Tư",
                "Thứ Năm",
                "Thứ Sáu"
        };

        timetableModel.setDataVector(new Object[][]{
                {"<html><div style='text-align:center;'><b style='font-size:13px; color:#0066CC;'>SÁNG</b><br><i style='font-size:10.5px; color:#64748B;'>(8h - 11h)</i></div></html>", "", "", "", "", ""},
                {"<html><div style='text-align:center;'><b style='font-size:13px; color:#C85A00;'>CHIỀU</b><br><i style='font-size:10.5px; color:#64748B;'>(14h - 17h)</i></div></html>", "", "", "", "", ""}
        }, headers);

        timetable.getColumnModel().getColumn(0).setMinWidth(110);
        timetable.getColumnModel().getColumn(0).setMaxWidth(130);
        timetable.getColumnModel().getColumn(0).setPreferredWidth(115);

        if (timetable.getParent() != null && timetable.getParent().getHeight() > 120) {
            timetable.setRowHeight(timetable.getParent().getHeight() / 2);
        }

        caTrucMap.clear();

        List<CaTruc> all = caTrucDAO.getAllCaTruc();
        for (CaTruc ca : all) {
            if (ca.getNgayTruc() == null || ca.getNgayTruc().trim().isEmpty()) continue;
            try {
                LocalDate date = LocalDate.parse(ca.getNgayTruc().trim());
                if (!date.isBefore(mondayOfWeek) && !date.isAfter(fridayOfWeek)) {
                    int col = date.getDayOfWeek().getValue();
                    int row = (ca.getBuoiTruc() != null && ca.getBuoiTruc().equalsIgnoreCase("Sáng")) ? 0 : 1;

                    if (col >= 1 && col <= 5) {
                        String key = row + "_" + col;
                        caTrucMap.put(key, ca);

                        String htmlContent;
                        String ten = (ca.getHoTen() != null && !ca.getHoTen().trim().isEmpty()) ? ca.getHoTen() : "";

                        if (isChoDuyetHuy(ca)) {
                            htmlContent = "<html><div style='text-align:center;'>"
                                    + "<div style='color:#D97706; font-size:10px; font-weight:bold;'>[XIN HỦY CA]</div>"
                                    + "<div style='color:#1E293B; font-size:11px; font-weight:bold; margin-top:6px;'>" + ten + "</div>"
                                    + "<div style='color:#64748B; font-size:9.5px; margin-top:4px;'>MSSV: " + ca.getMaSV() + "</div>"
                                    + "</div></html>";
                        } else if (ca.getMaSV() != null && !ca.getMaSV().trim().isEmpty()) {
                            htmlContent = "<html><div style='text-align:center;'>"
                                    + "<div style='color:#0066CC; font-size:10px; font-weight:bold;'>ĐÃ PHÂN CÔNG</div>"
                                    + "<div style='color:#1E293B; font-size:11px; font-weight:bold; margin-top:6px;'>" + ten + "</div>"
                                    + "<div style='color:#64748B; font-size:9.5px; margin-top:4px;'>MSSV: " + ca.getMaSV() + "</div>"
                                    + "</div></html>";
                        } else if ("Không trực".equalsIgnoreCase(ca.getTrangThai())) {
                            htmlContent = "<html><div style='text-align:center;'>"
                                    + "<div style='color:#64748B; font-size:11.5px; font-weight:bold;'>ĐÃ ĐÓNG CA</div>"
                                    + "<div style='color:#94A3B8; font-size:10px; font-style:italic; margin-top:4px;'>(Không trực)</div>"
                                    + "</div></html>";
                        } else {
                            htmlContent = "<html><div style='text-align:center;'>"
                                    + "<div style='color:#1E8449; font-size:11.5px; font-weight:bold;'>MỞ ĐĂNG KÝ</div>"
                                    + "<div style='color:#7A869A; font-size:10px; font-style:italic; margin-top:4px;'>(Chưa phân công)</div>"
                                    + "</div></html>";
                        }
                        timetableModel.setValueAt(htmlContent, row, col);
                    }
                }
            } catch (Exception ignored) {}
        }

        resetPanelChiTiet();
    }

    // Nhận diện ca xin hủy qua cả cột TrangThai lẫn cột GhiChu
    private boolean isChoDuyetHuy(CaTruc ca) {
        if (ca == null) return false;
        String tt = (ca.getTrangThai() != null) ? ca.getTrangThai().trim().toLowerCase() : "";
        String gc = (ca.getGhiChu() != null) ? ca.getGhiChu().trim().toLowerCase() : "";
        return tt.contains("hủy") || gc.contains("xin hủy") || gc.contains("chờ duyệt hủy");
    }

    // Chuẩn hóa chuỗi lý do xin hủy (tránh lặp ngoặc [Xin hủy: [Xin hủy: ...]])
    private String formatLyDoHuy(String ghiChu) {
        if (ghiChu == null || ghiChu.trim().isEmpty()) {
            return "[Xin hủy: Không có lý do]";
        }
        String text = ghiChu.trim();
        while (text.startsWith("[") && text.endsWith("]") && text.length() > 2) {
            text = text.substring(1, text.length() - 1).trim();
        }
        if (text.toLowerCase().startsWith("xin hủy")) {
            return "[" + text + "]";
        }
        return "[Xin hủy: " + text + "]";
    }

    private void hienThiChiTietCaDuocChon() {
        if (selectedCol <= 0 || selectedRow < 0) {
            resetPanelChiTiet();
            return;
        }

        LocalDate ngay = mondayOfWeek.plusDays(selectedCol - 1);
        String buoi = (selectedRow == 0) ? "Sáng" : "Chiều";
        lblNgayChon.setText("Ngày trực: " + ngay.format(dtf));
        lblCaChon.setText("Buổi trực: " + buoi + (selectedRow == 0 ? " (8h - 11h)" : " (14h - 17h)"));

        String key = selectedRow + "_" + selectedCol;
        selectedCaTruc = caTrucMap.get(key);

        if (selectedCaTruc != null) {
            btnPhanCong.setEnabled(true);
            btnDongMoCa.setEnabled(true);

            // Đồng bộ nhân sự hiện tại trên ComboBox nếu ca đã có người
            if (selectedCaTruc.getMaSV() != null && !selectedCaTruc.getMaSV().trim().isEmpty()) {
                for (int i = 0; i < cbChonNhanSu.getItemCount(); i++) {
                    if (cbChonNhanSu.getItemAt(i).startsWith(selectedCaTruc.getMaSV() + " ")) {
                        cbChonNhanSu.setSelectedIndex(i);
                        break;
                    }
                }
            }

            if (isChoDuyetHuy(selectedCaTruc)) {
                lblTrangThaiHienTai.setText("Trạng thái: Đang chờ duyệt hủy");
                lblTrangThaiHienTai.setForeground(new Color(217, 119, 6));
                lblLyDoHuy.setText("<html><i>" + formatLyDoHuy(selectedCaTruc.getGhiChu()) + "</i></html>");
                lblLyDoHuy.setVisible(true);

                btnHuyPhanCong.setText("Duyệt hủy ca này");
                btnHuyPhanCong.setEnabled(true);
            } else if (selectedCaTruc.getMaSV() != null && !selectedCaTruc.getMaSV().trim().isEmpty()) {
                lblTrangThaiHienTai.setText("Trạng thái: " + selectedCaTruc.getTrangThai());
                lblTrangThaiHienTai.setForeground(new Color(0, 102, 204));
                lblLyDoHuy.setText("");
                lblLyDoHuy.setVisible(false);

                btnHuyPhanCong.setText("Hủy phân công ca này");
                btnHuyPhanCong.setEnabled(true);
            } else {
                lblTrangThaiHienTai.setText("Trạng thái: " + selectedCaTruc.getTrangThai());
                lblTrangThaiHienTai.setForeground(new Color(80, 90, 100));
                lblLyDoHuy.setText("");
                lblLyDoHuy.setVisible(false);

                btnHuyPhanCong.setText("Hủy phân công ca này");
                btnHuyPhanCong.setEnabled(false);
            }

            if ("Không trực".equalsIgnoreCase(selectedCaTruc.getTrangThai())) {
                btnDongMoCa.setText("Mở lại ca trực");
            } else {
                btnDongMoCa.setText("Đóng ca này");
            }
        } else {
            lblTrangThaiHienTai.setText("Trạng thái: Chưa tạo ca");
            lblTrangThaiHienTai.setForeground(new Color(80, 90, 100));
            lblLyDoHuy.setText("");
            lblLyDoHuy.setVisible(false);

            btnPhanCong.setEnabled(false);
            btnHuyPhanCong.setText("Hủy phân công ca này");
            btnHuyPhanCong.setEnabled(false);
            btnDongMoCa.setEnabled(false);
        }
    }

    private void resetPanelChiTiet() {
        selectedCaTruc = null;
        selectedRow = -1;
        selectedCol = -1;
        lblNgayChon.setText("Ngày trực: (Chưa chọn)");
        lblCaChon.setText("Buổi trực: (Chưa chọn)");
        lblTrangThaiHienTai.setText("Trạng thái: --");
        lblTrangThaiHienTai.setForeground(new Color(80, 90, 100));
        lblLyDoHuy.setText("");
        lblLyDoHuy.setVisible(false);

        btnPhanCong.setEnabled(false);
        btnHuyPhanCong.setText("Hủy phân công ca này");
        btnHuyPhanCong.setEnabled(false);
        btnDongMoCa.setText("Đóng / Mở ca trực");
        btnDongMoCa.setEnabled(false);
    }

    private void xuLyPhanCong() {
        if (selectedCaTruc == null) return;

        String item = (String) cbChonNhanSu.getSelectedItem();
        if (item == null || item.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn nhân sự để phân công!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String[] parts = item.split(" - ");
        String maSV = parts[0].trim();
        String hoTen = parts.length > 1 ? parts[1].trim() : "";

        selectedCaTruc.setMaSV(maSV);
        selectedCaTruc.setHoTen(hoTen);
        selectedCaTruc.setTrangThai("Đã có người đăng ký");
        selectedCaTruc.setGhiChu(null);

        if (caTrucDAO.update(selectedCaTruc)) {
            JOptionPane.showMessageDialog(this, "Phân công thành công cho sinh viên: " + hoTen);
            loadDataToTimetable();
        } else {
            JOptionPane.showMessageDialog(this, "Phân công thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void xuLyHuyHoacDuyetHuyCa() {
        if (selectedCaTruc == null) return;

        if (isChoDuyetHuy(selectedCaTruc)) {
            String lyDo = formatLyDoHuy(selectedCaTruc.getGhiChu());

            Object[] options = {"Đồng ý duyệt hủy", "Từ chối xin hủy", "Đóng"};
            int choice = JOptionPane.showOptionDialog(
                    this,
                    "Thành viên: " + selectedCaTruc.getHoTen() + " (" + selectedCaTruc.getMaSV() + ")\n"
                    + "Nội dung: " + lyDo + "\n\n"
                    + "Vui lòng chọn phương án xử lý yêu cầu xin hủy ca trực này:",
                    "Phê duyệt yêu cầu xin hủy ca",
                    JOptionPane.YES_NO_CANCEL_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    options,
                    options[0]
            );

            if (choice == 0) { // Đồng ý duyệt hủy -> mở lại ca trống
                if (caTrucDAO.duyetHuyCaTruc(selectedCaTruc.getIdCa())) {
                    JOptionPane.showMessageDialog(this, "Đã duyệt hủy ca trực! Ca trực đã được mở lại để đăng ký.");
                    loadDataToTimetable();
                } else {
                    JOptionPane.showMessageDialog(this, "Duyệt hủy thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            } else if (choice == 1) { // Từ chối xin hủy -> giữ nguyên thành viên trực
                if (caTrucDAO.tuChoiHuyCaTruc(selectedCaTruc.getIdCa())) {
                    JOptionPane.showMessageDialog(this, "Đã từ chối yêu cầu xin hủy. Thành viên vẫn giữ ca trực này.");
                    loadDataToTimetable();
                } else {
                    JOptionPane.showMessageDialog(this, "Thao tác thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        } else {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Bạn có chắc muốn hủy phân công sinh viên trong ca trực này?",
                    "Xác nhận",
                    JOptionPane.YES_NO_OPTION
            );

            if (confirm == JOptionPane.YES_OPTION) {
                if (caTrucDAO.duyetHuyCaTruc(selectedCaTruc.getIdCa())) {
                    JOptionPane.showMessageDialog(this, "Đã hủy phân công ca trực!");
                    loadDataToTimetable();
                } else {
                    JOptionPane.showMessageDialog(this, "Thao tác thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    private void xuLyDongMoCa() {
        if (selectedCaTruc == null) return;

        boolean isCurrentlyClosed = "Không trực".equalsIgnoreCase(selectedCaTruc.getTrangThai());
        String newStatus = isCurrentlyClosed ? "Mở đăng ký" : "Không trực";

        selectedCaTruc.setTrangThai(newStatus);
        if ("Không trực".equals(newStatus)) {
            selectedCaTruc.setMaSV(null);
            selectedCaTruc.setHoTen(null);
            selectedCaTruc.setGhiChu(null);
        }

        if (caTrucDAO.update(selectedCaTruc)) {
            JOptionPane.showMessageDialog(this, "Đã cập nhật trạng thái ca trực thành: " + newStatus);
            loadDataToTimetable();
        } else {
            JOptionPane.showMessageDialog(this, "Cập nhật thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu menuHeThong = new JMenu("Hệ thống");
        JMenuItem menuDangXuat = new JMenuItem("Đăng xuất");
        JMenuItem menuThoat = new JMenuItem("Thoát");

        menuDangXuat.addActionListener(e -> {
            new LoginView().setVisible(true);
            this.dispose();
        });
        menuThoat.addActionListener(e -> System.exit(0));

        menuHeThong.add(menuDangXuat);
        menuHeThong.addSeparator();
        menuHeThong.add(menuThoat);

        JMenu menuQuanLy = new JMenu("Quản lý chức năng");
        menuNhanSu = new JMenuItem("Quản lý Nhân sự");
        menuCaTruc = new JMenuItem("Quản lý Ca trực");
        menuSuKien = new JMenuItem("Quản lý Sự kiện");
        menuTruyenThong = new JMenuItem("Quản lý Truyền thông");
        menuXuatThongKe = new JMenuItem("Xuất thống kê Excel");

        menuNhanSu.addActionListener(e -> {
            new NhanSuView(currentUser).setVisible(true);
            this.dispose();
        });

        menuCaTruc.addActionListener(e -> loadDataToTimetable());

        menuSuKien.addActionListener(e -> {
            new SuKienView(currentUser).setVisible(true);
            this.dispose();
        });

        menuTruyenThong.addActionListener(e -> {
            new TruyenThongView(currentUser).setVisible(true);
            this.dispose();
        });

        menuXuatThongKe.addActionListener(e -> {
            String[] options = {"Thống kê hoạt động thành viên (7 cột)", "Xuất lịch trực tuần đang hiển thị"};
            int choice = JOptionPane.showOptionDialog(
                    this,
                    "Chọn loại báo cáo Excel muốn xuất:",
                    "Xuất thống kê Excel",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    options,
                    options[0]
            );
            if (choice == 0) {
                ExcelExporter.exportThongKeTongHop(this);
            } else if (choice == 1) {
                ExcelExporter.exportTableToExcel(
                        this, timetable, "BÁO CÁO LỊCH TRỰC VĂN PHÒNG ĐOÀN (" + lblTuanHienTai.getText() + ")", "LichTruc_Tuan"
                );
            }
        });

        menuQuanLy.add(menuNhanSu);
        menuQuanLy.add(menuCaTruc);
        menuQuanLy.add(menuSuKien);
        menuQuanLy.add(menuTruyenThong);
        menuQuanLy.add(menuXuatThongKe);

        // Phân quyền Menu Bar cho Ban Điều hành (ID_VaiTro == 2)
        if (currentUser != null && currentUser.getIdVaiTro() == 2) {
            Integer idBan = currentUser.getIdBan();
            boolean quyenCaTruc = (idBan != null && idBan == 1);
            boolean quyenSuKien = (idBan != null && idBan == 2);
            boolean quyenTruyenThong = (idBan != null && idBan == 3);
            boolean quyenXuatBaoCao = false;

            PhanQuyen pq = nhanSuDAO.getPhanQuyenByUsername(currentUser.getTenDangNhap());
            if (pq != null) {
                quyenCaTruc = quyenCaTruc || pq.isQuyenDoiNgoai();
                quyenSuKien = quyenSuKien || pq.isQuyenSuKien();
                quyenTruyenThong = quyenTruyenThong || pq.isQuyenTruyenThong();
                quyenXuatBaoCao = pq.isQuyenXuatBaoCao();
            }

            menuCaTruc.setEnabled(quyenCaTruc);
            menuSuKien.setEnabled(quyenSuKien);
            menuTruyenThong.setEnabled(quyenTruyenThong);
            menuXuatThongKe.setEnabled(quyenXuatBaoCao);
        }

        menuBar.add(menuHeThong);
        menuBar.add(menuQuanLy);
        return menuBar;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CaTrucView(null).setVisible(true));
    }
}
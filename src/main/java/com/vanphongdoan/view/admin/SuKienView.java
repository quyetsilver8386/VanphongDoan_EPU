package com.vanphongdoan.view.admin;

import com.vanphongdoan.dao.NhanSuDAO;
import com.vanphongdoan.dao.SuKienDAO;
import com.vanphongdoan.model.NhanSu;
import com.vanphongdoan.model.PhanQuyen;
import com.vanphongdoan.model.SuKien;
import com.vanphongdoan.util.ExcelExporter;
import com.vanphongdoan.view.LoginView;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class SuKienView extends JFrame {

    private NhanSu currentUser;
    private SuKienDAO suKienDAO = new SuKienDAO();
    private NhanSuDAO nhanSuDAO = new NhanSuDAO();

    // Form bên trái
    private JTextField txtMaSK, txtTenSK, txtNgayToChuc, txtDiaDiem, txtKinhPhi, txtViTriTuyen;
    private JComboBox<String> cbTrangThai;
    private JButton btnThem, btnCapNhat, btnXoa, btnLamMoi;

    // Bảng & tìm kiếm sự kiện (nửa trên bên phải)
    private JTextField txtTimKiem;
    private JComboBox<String> cbFilterTrangThai;
    private JTable table;
    private DefaultTableModel tableModel;

    // Bảng & điều phối nhân sự tham gia / duyệt hủy (nửa dưới bên phải)
    private JComboBox<String> cbNhanSuThamGia;
    private JComboBox<String> cbViTriThamGia;
    private JButton btnPhanCongViTri;
    private JButton btnHuyHoacDuyetHuy;
    private JTable tblThamGia;
    private DefaultTableModel modelThamGia;

    private int selectedIdSuKien = -1;
    private DecimalFormat df = new DecimalFormat("#,###");

    private static final DateTimeFormatter UI_DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter SQL_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final Color BTN_BLUE   = new Color(0, 102, 204);
    private static final Color BTN_RED    = new Color(220, 53, 69);
    private static final Color BTN_ORANGE = new Color(230, 126, 34);

    public SuKienView() {
        this(null);
    }

    public SuKienView(NhanSu user) {
        this.currentUser = user;

        // 1. Kiểm soát quyền bảo mật: Cho phép Ban Sự kiện (ID_Ban == 2) HOẶC được Admin cấp quyền
        if (currentUser != null && currentUser.getIdVaiTro() == 2) {
            boolean coQuyen = (currentUser.getIdBan() != null && currentUser.getIdBan() == 2);
            PhanQuyen pq = nhanSuDAO.getPhanQuyenByUsername(currentUser.getTenDangNhap());
            if (pq != null && pq.isQuyenSuKien()) {
                coQuyen = true;
            }

            if (!coQuyen) {
                JOptionPane.showMessageDialog(this,
                        "Bạn không có quyền truy cập Quản lý Sự kiện!",
                        "Từ chối truy cập", JOptionPane.WARNING_MESSAGE);
                new NhanSuView(currentUser).setVisible(true);
                this.dispose();
                return;
            }
        }

        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {}

        initComponents();
        loadNhanSuToComboBox();
        loadDataToTable();
    }

    private void initComponents() {
        setTitle("QUẢN LÝ SỰ KIỆN VĂN PHÒNG ĐOÀN - EPU");
        setSize(1240, 740);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        setJMenuBar(createMenuBar());

        // 1. HEADER
        JPanel panelHeader = new JPanel(new BorderLayout());
        panelHeader.setBackground(new Color(0, 102, 204));
        panelHeader.setBorder(new EmptyBorder(12, 18, 12, 18));

        JLabel lblTitle = new JLabel("QUẢN LÝ KẾ HOẠCH VÀ TỔ CHỨC SỰ KIỆN");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTitle.setForeground(Color.WHITE);

        String tenUser = (currentUser != null && currentUser.getHoTen() != null)
                ? currentUser.getHoTen() : "Quản trị viên Văn phòng Đoàn";
        JLabel lblUser = new JLabel("Xin chào: " + tenUser);
        lblUser.setFont(new Font("Segoe UI", Font.ITALIC, 13));
        lblUser.setForeground(Color.WHITE);

        panelHeader.add(lblTitle, BorderLayout.WEST);
        panelHeader.add(lblUser, BorderLayout.EAST);
        add(panelHeader, BorderLayout.NORTH);

        // 2. PANEL FORM BÊN TRÁI
        JPanel panelLeft = new JPanel(new BorderLayout());
        panelLeft.setPreferredSize(new Dimension(340, 0));
        panelLeft.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Thông tin sự kiện",
                TitledBorder.LEFT, TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12)
        ));

        JPanel panelFields = new JPanel(new GridBagLayout());
        panelFields.setBorder(new EmptyBorder(12, 12, 12, 12));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 5, 7, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        txtMaSK = new JTextField();
        txtMaSK.setEditable(false);
        txtMaSK.setBackground(new Color(235, 238, 242));
        txtMaSK.setToolTipText("Mã sự kiện tự động sinh");

        txtTenSK = new JTextField();

        txtNgayToChuc = new JTextField() {
            private final String placeholder = "dd-MM-yyyy";

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && !isFocusOwner()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(new Color(148, 163, 184));
                    g2.setFont(getFont().deriveFont(Font.PLAIN));
                    Insets ins = getInsets();
                    int y = (getHeight() + g2.getFontMetrics().getAscent() - g2.getFontMetrics().getDescent()) / 2;
                    g2.drawString(placeholder, ins.left + 2, y);
                    g2.dispose();
                }
            }
        };
        txtNgayToChuc.setToolTipText("Nhập ngày-tháng-năm theo định dạng dd-MM-yyyy (VD: 12-12-2026)");
        txtNgayToChuc.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                txtNgayToChuc.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                txtNgayToChuc.repaint();
            }
        });

        txtDiaDiem = new JTextField();
        txtKinhPhi = new JTextField("0");
        cbTrangThai = new JComboBox<>(new String[]{"Sắp diễn ra", "Đang diễn ra", "Đã kết thúc", "Tạm hoãn"});

        addFormField(panelFields, "Mã sự kiện:", txtMaSK, gbc, 0);
        addFormField(panelFields, "Tên sự kiện:", txtTenSK, gbc, 1);
        addFormField(panelFields, "Ngày tổ chức:", txtNgayToChuc, gbc, 2);
        addFormField(panelFields, "Địa điểm:", txtDiaDiem, gbc, 3);
        addFormField(panelFields, "Kinh phí (VNĐ):", txtKinhPhi, gbc, 4);

        // Khởi tạo ô Vị trí tuyển kèm nút "Chọn..." tích chọn nhiều vị trí
        txtViTriTuyen = new JTextField("MC, Lễ tân, Chạy sự kiện, Hậu cần");
        txtViTriTuyen.setToolTipText("Bấm nút Chọn để tích nhiều vị trí hoặc gõ thêm trực tiếp");

        JButton btnChonViTri = new JButton("Chọn...");
        btnChonViTri.setMargin(new Insets(2, 8, 2, 8));
        btnChonViTri.setFocusPainted(false);

        JPopupMenu popupViTri = new JPopupMenu();
        String[] danhSachViTri = {
                "MC",
                "Lễ tân",
                "Chạy sự kiện",
                "Hậu cần",
                "Kỹ thuật / Âm thanh",
                "Truyền thông / Media",
                "An ninh / Điều phối"
        };
        List<JCheckBoxMenuItem> checkItems = new ArrayList<>();

        for (String vt : danhSachViTri) {
            JCheckBoxMenuItem item = new JCheckBoxMenuItem(vt);
            item.putClientProperty("CheckBoxMenuItem.doNotCloseOnMouseClick", Boolean.TRUE);
            item.addActionListener(e -> {
                List<String> selected = new ArrayList<>();
                for (JCheckBoxMenuItem cb : checkItems) {
                    if (cb.isSelected()) {
                        selected.add(cb.getText());
                    }
                }
                txtViTriTuyen.setText(String.join(", ", selected));
            });
            checkItems.add(item);
            popupViTri.add(item);
        }

        btnChonViTri.addActionListener(e -> {
            String currentText = txtViTriTuyen.getText();
            for (JCheckBoxMenuItem cb : checkItems) {
                cb.setSelected(currentText.contains(cb.getText()));
            }
            popupViTri.show(btnChonViTri, 0, btnChonViTri.getHeight());
        });

        JPanel pnlViTriWrapper = new JPanel(new BorderLayout(4, 0));
        pnlViTriWrapper.add(txtViTriTuyen, BorderLayout.CENTER);
        pnlViTriWrapper.add(btnChonViTri, BorderLayout.EAST);

        addFormField(panelFields, "Vị trí tuyển:", pnlViTriWrapper, gbc, 5);
        addFormField(panelFields, "Trạng thái:", cbTrangThai, gbc, 6);

        panelLeft.add(panelFields, BorderLayout.NORTH);

        // Cụm 4 nút bấm phía dưới
        JPanel panelButtons = new JPanel(new GridLayout(2, 2, 10, 10));
        panelButtons.setBorder(new EmptyBorder(10, 12, 14, 12));

        btnThem = new JButton("Thêm mới");
        btnCapNhat = new JButton("Cập nhật");
        btnXoa = new JButton("Xóa bỏ");
        btnLamMoi = new JButton("Làm mới");

        Dimension btnDim = new Dimension(0, 34);
        btnThem.setPreferredSize(btnDim);
        btnCapNhat.setPreferredSize(btnDim);
        btnXoa.setPreferredSize(btnDim);
        btnLamMoi.setPreferredSize(btnDim);

        panelButtons.add(btnThem);
        panelButtons.add(btnCapNhat);
        panelButtons.add(btnXoa);
        panelButtons.add(btnLamMoi);

        panelLeft.add(panelButtons, BorderLayout.SOUTH);

        // 3. PANEL BÊN PHẢI: CHIA 2 TẦNG (DANH SÁCH SỰ KIỆN + NHÂN SỰ THAM GIA & DUYỆT HỦY)
        JPanel panelRightContainer = new JPanel(new GridBagLayout());
        GridBagConstraints rgbc = new GridBagConstraints();
        rgbc.gridx = 0;
        rgbc.fill = GridBagConstraints.BOTH;
        rgbc.weightx = 1.0;

        // --- TẦNG TRÊN: DANH SÁCH SỰ KIỆN TRONG HỆ THỐNG ---
        JPanel panelCenter = new JPanel(new BorderLayout(6, 6));
        panelCenter.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Danh sách sự kiện trong hệ thống",
                TitledBorder.LEFT, TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12)
        ));

        JPanel panelSearch = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        txtTimKiem = new JTextField(16);
        txtTimKiem.setPreferredSize(new Dimension(180, 28));

        JButton btnTimKiem = new JButton("Tìm kiếm");
        cbFilterTrangThai = new JComboBox<>(new String[]{"-- Tất cả trạng thái --", "Sắp diễn ra", "Đang diễn ra", "Đã kết thúc", "Tạm hoãn"});
        cbFilterTrangThai.setPreferredSize(new Dimension(165, 28));

        panelSearch.add(new JLabel("Tìm kiếm:"));
        panelSearch.add(txtTimKiem);
        panelSearch.add(btnTimKiem);
        panelSearch.add(new JLabel("Lọc:"));
        panelSearch.add(cbFilterTrangThai);

        panelCenter.add(panelSearch, BorderLayout.NORTH);

        String[] columns = {"Mã SK", "Tên sự kiện", "Ngày tổ chức", "Địa điểm", "Kinh phí (VNĐ)", "Vị trí mở tuyển", "Trạng thái"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));

        table.getColumnModel().getColumn(0).setMaxWidth(65);
        table.getColumnModel().getColumn(1).setPreferredWidth(210);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        table.getColumnModel().getColumn(4).setPreferredWidth(110);
        table.getColumnModel().getColumn(5).setPreferredWidth(190);
        table.getColumnModel().getColumn(6).setPreferredWidth(100);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        table.getColumnModel().getColumn(2).setCellRenderer(centerRenderer);
        table.getColumnModel().getColumn(6).setCellRenderer(centerRenderer);

        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);

        panelCenter.add(new JScrollPane(table), BorderLayout.CENTER);

        rgbc.gridy = 0;
        rgbc.weighty = 0.54;
        rgbc.insets = new Insets(0, 0, 8, 0);
        panelRightContainer.add(panelCenter, rgbc);

        // --- TẦNG DƯỚI: NHÂN SỰ THAM GIA & DUYỆT YÊU CẦU HỦY ---
        JPanel panelBottom = new JPanel(new BorderLayout(6, 6));
        panelBottom.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Nhân sự tham gia và duyệt yêu cầu hủy của sự kiện đang chọn",
                TitledBorder.LEFT, TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12)
        ));

        JPanel panelThamGiaBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        cbNhanSuThamGia = new JComboBox<>();
        cbNhanSuThamGia.setPreferredSize(new Dimension(205, 29));

        cbViTriThamGia = new JComboBox<>(danhSachViTri);
        cbViTriThamGia.setPreferredSize(new Dimension(145, 29));

        btnPhanCongViTri = createFlatActionButton("Phân công / Đổi vị trí", BTN_BLUE);
        btnPhanCongViTri.setPreferredSize(new Dimension(160, 29));

        btnHuyHoacDuyetHuy = createFlatActionButton("Hủy / Duyệt hủy", BTN_RED);
        btnHuyHoacDuyetHuy.setPreferredSize(new Dimension(145, 29));

        panelThamGiaBar.add(new JLabel("Nhân sự:"));
        panelThamGiaBar.add(cbNhanSuThamGia);
        panelThamGiaBar.add(new JLabel("Vị trí:"));
        panelThamGiaBar.add(cbViTriThamGia);
        panelThamGiaBar.add(btnPhanCongViTri);
        panelThamGiaBar.add(btnHuyHoacDuyetHuy);

        panelBottom.add(panelThamGiaBar, BorderLayout.NORTH);

        String[] colsTG = {"Mã SV", "Họ và tên", "Lớp", "Vị trí đảm nhận", "Trạng thái", "Ghi chú / Lý do xin hủy"};
        modelThamGia = new DefaultTableModel(colsTG, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        tblThamGia = new JTable(modelThamGia);
        tblThamGia.setRowHeight(26);
        tblThamGia.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblThamGia.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));

        tblThamGia.getColumnModel().getColumn(0).setPreferredWidth(95);
        tblThamGia.getColumnModel().getColumn(1).setPreferredWidth(155);
        tblThamGia.getColumnModel().getColumn(2).setPreferredWidth(85);
        tblThamGia.getColumnModel().getColumn(3).setPreferredWidth(120);
        tblThamGia.getColumnModel().getColumn(4).setPreferredWidth(135);
        tblThamGia.getColumnModel().getColumn(5).setPreferredWidth(210);

        // Tô màu nền cam nhạt cho dòng đang chờ duyệt hủy
        tblThamGia.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                String tt = String.valueOf(tbl.getValueAt(row, 4)).toLowerCase();

                if (!isSelected) {
                    if (tt.contains("hủy")) {
                        c.setBackground(new Color(255, 238, 204));
                        c.setForeground(new Color(146, 64, 14));
                    } else {
                        c.setBackground(Color.WHITE);
                        c.setForeground(new Color(30, 41, 59));
                    }
                }
                c.setHorizontalAlignment((column == 0 || column == 2) ? SwingConstants.CENTER : SwingConstants.LEFT);
                return c;
            }
        });

        panelBottom.add(new JScrollPane(tblThamGia), BorderLayout.CENTER);

        rgbc.gridy = 1;
        rgbc.weighty = 0.46;
        rgbc.insets = new Insets(0, 0, 0, 0);
        panelRightContainer.add(panelBottom, rgbc);

        // Container chính
        JPanel panelMain = new JPanel(new BorderLayout(10, 10));
        panelMain.setBorder(new EmptyBorder(0, 10, 10, 10));
        panelMain.add(panelLeft, BorderLayout.WEST);
        panelMain.add(panelRightContainer, BorderLayout.CENTER);
        add(panelMain, BorderLayout.CENTER);

        // ==================== SỰ KIỆN ====================
        btnTimKiem.addActionListener(e -> loadDataToTable());
        txtTimKiem.addActionListener(e -> loadDataToTable());
        cbFilterTrangThai.addActionListener(e -> loadDataToTable());

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                hienThiChiTietSuKienDuocChon();
            }
        });

        // Chọn dòng nhân sự bên dưới -> đồng bộ ComboBox & đổi màu nút duyệt hủy
        tblThamGia.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int r = tblThamGia.getSelectedRow();
                if (r >= 0) {
                    String maSV = String.valueOf(modelThamGia.getValueAt(r, 0));
                    String viTri = String.valueOf(modelThamGia.getValueAt(r, 3));
                    String trangThai = String.valueOf(modelThamGia.getValueAt(r, 4));

                    for (int i = 0; i < cbNhanSuThamGia.getItemCount(); i++) {
                        if (cbNhanSuThamGia.getItemAt(i).startsWith(maSV + " ")) {
                            cbNhanSuThamGia.setSelectedIndex(i);
                            break;
                        }
                    }
                    cbViTriThamGia.setSelectedItem(viTri);

                    if (trangThai.toLowerCase().contains("hủy")) {
                        btnHuyHoacDuyetHuy.setText("Duyệt hủy đăng ký");
                        btnHuyHoacDuyetHuy.setBackground(BTN_ORANGE);
                    } else {
                        btnHuyHoacDuyetHuy.setText("Hủy phân công");
                        btnHuyHoacDuyetHuy.setBackground(BTN_RED);
                    }
                }
            }
        });

        btnThem.addActionListener(e -> xuLyThem());
        btnCapNhat.addActionListener(e -> xuLyCapNhat());
        btnXoa.addActionListener(e -> xuLyXoa());
        btnLamMoi.addActionListener(e -> clearForm());

        btnPhanCongViTri.addActionListener(e -> xuLyPhanCongHoacDoiViTri());
        btnHuyHoacDuyetHuy.addActionListener(e -> xuLyHuyHoacDuyetHuyThamGia());
    }

    private JButton createFlatActionButton(String text, Color bg) {
        JButton btn = new JButton(text) {
            private boolean hovered = false;

            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovered = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovered = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Color base = getBackground();
                g2.setColor(hovered ? base.darker() : base);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void addFormField(JPanel panel, String label, JComponent comp, GridBagConstraints gbc, int row) {
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.35;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 0.65;
        comp.setPreferredSize(new Dimension(0, 28));
        panel.add(comp, gbc);
    }

    private void loadNhanSuToComboBox() {
        cbNhanSuThamGia.removeAllItems();
        List<NhanSu> list = nhanSuDAO.getAllThanhVien();
        if (list == null) return;
        for (NhanSu ns : list) {
            cbNhanSuThamGia.addItem(ns.getMaSV() + " - " + ns.getHoTen());
        }
    }

    private void loadDataToTable() {
        tableModel.setRowCount(0);
        String kw = txtTimKiem.getText().trim().toLowerCase();
        String filterTT = cbFilterTrangThai.getSelectedIndex() > 0
                ? cbFilterTrangThai.getSelectedItem().toString() : "";

        List<SuKien> list = suKienDAO.getAllSuKien();
        if (list == null) return;

        for (SuKien sk : list) {
            if (!filterTT.isEmpty() && (sk.getTrangThai() == null || !sk.getTrangThai().equalsIgnoreCase(filterTT))) {
                continue;
            }
            if (!kw.isEmpty()) {
                String ten = sk.getTenSuKien() != null ? sk.getTenSuKien().toLowerCase() : "";
                String dd = sk.getDiaDiem() != null ? sk.getDiaDiem().toLowerCase() : "";
                if (!ten.contains(kw) && !dd.contains(kw)) continue;
            }

            String viTri = (sk.getViTriTuyen() != null) ? sk.getViTriTuyen() : "";

            tableModel.addRow(new Object[]{
                    sk.getIdSuKien(),
                    sk.getTenSuKien(),
                    toUiDateString(sk.getNgayToChuc()),
                    sk.getDiaDiem(),
                    df.format(sk.getKinhPhi()),
                    viTri,
                    sk.getTrangThai()
            });
        }

        if (tableModel.getRowCount() > 0) {
            table.setRowSelectionInterval(0, 0);
            hienThiChiTietSuKienDuocChon();
        } else {
            selectedIdSuKien = -1;
            modelThamGia.setRowCount(0);
        }
    }

    private void hienThiChiTietSuKienDuocChon() {
        int row = table.getSelectedRow();
        if (row < 0) return;

        selectedIdSuKien = Integer.parseInt(tableModel.getValueAt(row, 0).toString());
        txtMaSK.setText(String.valueOf(selectedIdSuKien));
        txtTenSK.setText(tableModel.getValueAt(row, 1).toString());
        txtNgayToChuc.setText(toUiDateString(tableModel.getValueAt(row, 2).toString()));
        txtDiaDiem.setText(tableModel.getValueAt(row, 3).toString());
        txtKinhPhi.setText(tableModel.getValueAt(row, 4).toString().replace(",", "").replace(".", ""));

        String viTriStr = tableModel.getValueAt(row, 5).toString();
        txtViTriTuyen.setText(viTriStr);
        cbTrangThai.setSelectedItem(tableModel.getValueAt(row, 6).toString());

        // Nạp ComboBox Vị trí theo danh sách vị trí tuyển của sự kiện đang chọn
        cbViTriThamGia.removeAllItems();
        if (viTriStr != null && !viTriStr.trim().isEmpty()) {
            for (String vt : viTriStr.split(",")) {
                if (!vt.trim().isEmpty()) {
                    cbViTriThamGia.addItem(vt.trim());
                }
            }
        }
        if (cbViTriThamGia.getItemCount() == 0) {
            String[] defaults = {"MC", "Lễ tân", "Chạy sự kiện", "Hậu cần", "Kỹ thuật / Âm thanh", "Truyền thông / Media", "An ninh / Điều phối"};
            for (String d : defaults) cbViTriThamGia.addItem(d);
        }

        loadDanhSachThamGia();
    }

    private void loadDanhSachThamGia() {
        modelThamGia.setRowCount(0);
        btnHuyHoacDuyetHuy.setText("Hủy / Duyệt hủy");
        btnHuyHoacDuyetHuy.setBackground(BTN_RED);

        if (selectedIdSuKien <= 0) return;

        List<Object[]> rows = suKienDAO.getDanhSachThamGiaBySuKien(selectedIdSuKien);
        for (Object[] r : rows) {
            modelThamGia.addRow(r);
        }
    }

    private void xuLyPhanCongHoacDoiViTri() {
        if (selectedIdSuKien <= 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một sự kiện ở bảng trên!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String nsItem = (String) cbNhanSuThamGia.getSelectedItem();
        String viTri = (String) cbViTriThamGia.getSelectedItem();
        if (nsItem == null || viTri == null) return;

        String maSV = nsItem.split(" - ")[0].trim();
        if (suKienDAO.phanCongHoacDoiViTri(selectedIdSuKien, maSV, viTri)) {
            JOptionPane.showMessageDialog(this, "Đã cập nhật phân công vị trí [" + viTri + "] cho nhân sự!");
            loadDanhSachThamGia();
        } else {
            JOptionPane.showMessageDialog(this, "Phân công thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void xuLyHuyHoacDuyetHuyThamGia() {
        if (selectedIdSuKien <= 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một sự kiện!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int row = tblThamGia.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một nhân sự trong bảng tham gia bên dưới!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String maSV = String.valueOf(modelThamGia.getValueAt(row, 0));
        String hoTen = String.valueOf(modelThamGia.getValueAt(row, 1));
        String trangThai = String.valueOf(modelThamGia.getValueAt(row, 4));
        String lyDo = String.valueOf(modelThamGia.getValueAt(row, 5));

        if (trangThai.toLowerCase().contains("hủy")) {
            Object[] options = {"Đồng ý duyệt hủy", "Từ chối xin hủy", "Đóng"};
            int choice = JOptionPane.showOptionDialog(
                    this,
                    "Thành viên: " + hoTen + " (" + maSV + ")\n"
                    + "Nội dung: " + (lyDo.isEmpty() ? "Không có lý do" : lyDo) + "\n\n"
                    + "Vui lòng chọn phương án xử lý yêu cầu xin hủy tham gia sự kiện:",
                    "Phê duyệt yêu cầu hủy đăng ký sự kiện",
                    JOptionPane.YES_NO_CANCEL_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    options,
                    options[0]
            );

            if (choice == 0) {
                if (suKienDAO.huyHoacDuyetHuyThamGia(selectedIdSuKien, maSV)) {
                    JOptionPane.showMessageDialog(this, "Đã duyệt hủy đăng ký sự kiện cho " + hoTen + "!");
                    loadDanhSachThamGia();
                } else {
                    JOptionPane.showMessageDialog(this, "Duyệt hủy thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            } else if (choice == 1) {
                if (suKienDAO.tuChoiHuyThamGia(selectedIdSuKien, maSV)) {
                    JOptionPane.showMessageDialog(this, "Đã từ chối yêu cầu xin hủy. Thành viên tiếp tục tham gia sự kiện.");
                    loadDanhSachThamGia();
                } else {
                    JOptionPane.showMessageDialog(this, "Thao tác thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        } else {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Bạn có chắc chắn muốn hủy phân công của " + hoTen + " khỏi sự kiện này?",
                    "Xác nhận hủy phân công",
                    JOptionPane.YES_NO_OPTION
            );
            if (confirm == JOptionPane.YES_OPTION) {
                if (suKienDAO.huyHoacDuyetHuyThamGia(selectedIdSuKien, maSV)) {
                    JOptionPane.showMessageDialog(this, "Đã hủy phân công thành công!");
                    loadDanhSachThamGia();
                } else {
                    JOptionPane.showMessageDialog(this, "Thao tác thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    private SuKien getFormData() {
        SuKien sk = new SuKien();
        if (!txtMaSK.getText().trim().isEmpty()) {
            sk.setIdSuKien(Integer.parseInt(txtMaSK.getText().trim()));
        }
        sk.setTenSuKien(txtTenSK.getText().trim());
        sk.setNgayToChuc(toSqlDateString(txtNgayToChuc.getText()));
        sk.setDiaDiem(txtDiaDiem.getText().trim());
        try {
            String kp = txtKinhPhi.getText().trim().replace(",", "").replace(".", "");
            sk.setKinhPhi(kp.isEmpty() ? 0 : Double.parseDouble(kp));
        } catch (NumberFormatException e) {
            sk.setKinhPhi(0);
        }
        sk.setViTriTuyen(txtViTriTuyen.getText().trim());
        sk.setTrangThai(cbTrangThai.getSelectedItem().toString());
        return sk;
    }

    private void xuLyThem() {
        String ngaySql = toSqlDateString(txtNgayToChuc.getText());
        if (txtTenSK.getText().trim().isEmpty() || ngaySql == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập Tên sự kiện và Ngày tổ chức đúng dạng dd-MM-yyyy (VD: 12-12-2026)!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (suKienDAO.insertSuKien(getFormData())) {
            JOptionPane.showMessageDialog(this, "Thêm sự kiện thành công!");
            loadDataToTable();
            clearForm();
        } else {
            JOptionPane.showMessageDialog(this, "Thêm thất bại! Kiểm tra lại dữ liệu và định dạng ngày (dd-MM-yyyy).", "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void xuLyCapNhat() {
        if (txtMaSK.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn sự kiện cần cập nhật trên bảng!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (toSqlDateString(txtNgayToChuc.getText()) == null) {
            JOptionPane.showMessageDialog(this, "Ngày tổ chức không hợp lệ! Vui lòng nhập theo dạng dd-MM-yyyy (VD: 12-12-2026).", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (suKienDAO.updateSuKien(getFormData())) {
            JOptionPane.showMessageDialog(this, "Cập nhật sự kiện thành công!");
            loadDataToTable();
        } else {
            JOptionPane.showMessageDialog(this, "Cập nhật thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void xuLyXoa() {
        if (txtMaSK.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn sự kiện cần xóa trên bảng!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Bạn có chắc muốn xóa sự kiện này?", "Xác nhận", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            int id = Integer.parseInt(txtMaSK.getText().trim());
            suKienDAO.deleteBySuKien(id);
            if (suKienDAO.deleteSuKien(id)) {
                JOptionPane.showMessageDialog(this, "Đã xóa sự kiện!");
                clearForm();
                loadDataToTable();
            } else {
                JOptionPane.showMessageDialog(this, "Xóa thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void clearForm() {
        txtMaSK.setText("");
        txtTenSK.setText("");
        txtNgayToChuc.setText("");
        txtDiaDiem.setText("");
        txtKinhPhi.setText("0");
        txtViTriTuyen.setText("MC, Lễ tân, Chạy sự kiện, Hậu cần");
        cbTrangThai.setSelectedIndex(0);
        table.clearSelection();
        selectedIdSuKien = -1;
        modelThamGia.setRowCount(0);
        txtNgayToChuc.repaint();
    }

    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        JMenu menuHeThong = new JMenu("Hệ thống");
        JMenuItem menuDangXuat = new JMenuItem("Đăng xuất");
        JMenuItem menuThoat = new JMenuItem("Thoát");

        menuDangXuat.addActionListener(e -> { new LoginView().setVisible(true); this.dispose(); });
        menuThoat.addActionListener(e -> System.exit(0));
        menuHeThong.add(menuDangXuat); menuHeThong.addSeparator(); menuHeThong.add(menuThoat);

        JMenu menuChucNang = new JMenu("Quản lý Chức năng");
        JMenuItem menuNhanSu = new JMenuItem("Quản lý Nhân sự");
        JMenuItem menuCaTruc = new JMenuItem("Quản lý Ca trực");
        JMenuItem menuSuKien = new JMenuItem("Quản lý Sự kiện");
        JMenuItem menuTruyenThong = new JMenuItem("Quản lý Truyền thông");
        JMenuItem menuXuatThongKe = new JMenuItem("Xuất thống kê Excel");

        menuNhanSu.addActionListener(e -> { new NhanSuView(currentUser).setVisible(true); this.dispose(); });
        menuCaTruc.addActionListener(e -> { new CaTrucView(currentUser).setVisible(true); this.dispose(); });
        menuSuKien.addActionListener(e -> loadDataToTable());
        menuTruyenThong.addActionListener(e -> { new TruyenThongView(currentUser).setVisible(true); this.dispose(); });

        menuXuatThongKe.addActionListener(e -> {
            String[] options = {"Thống kê hoạt động thành viên (7 cột)", "Xuất danh sách sự kiện đang hiển thị"};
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
                        this, table, "BÁO CÁO DANH SÁCH SỰ KIỆN & HOẠT ĐỘNG ĐOÀN", "DanhSach_SuKien"
                );
            }
        });

        menuChucNang.add(menuNhanSu);
        menuChucNang.add(menuCaTruc);
        menuChucNang.add(menuSuKien);
        menuChucNang.add(menuTruyenThong);
        menuChucNang.add(menuXuatThongKe);

        // Phân quyền Menu Bar đồng bộ với NhanSuView và CaTrucView
        if (currentUser != null && currentUser.getIdVaiTro() == 2) {
            boolean quyenCaTruc = false;
            boolean quyenSuKien = false;
            boolean quyenTruyenThong = false;
            boolean quyenXuatBaoCao = false;

            PhanQuyen pq = nhanSuDAO.getPhanQuyenByUsername(currentUser.getTenDangNhap());
            if (pq != null) {
                quyenCaTruc = pq.isQuyenDoiNgoai();
                quyenSuKien = pq.isQuyenSuKien();
                quyenTruyenThong = pq.isQuyenTruyenThong();
                quyenXuatBaoCao = pq.isQuyenXuatBaoCao();
            }

            menuCaTruc.setEnabled(quyenCaTruc);
            menuSuKien.setEnabled(quyenSuKien);
            menuTruyenThong.setEnabled(quyenTruyenThong);
            menuXuatThongKe.setEnabled(quyenXuatBaoCao);
        }

        menuBar.add(menuHeThong);
        menuBar.add(menuChucNang);
        return menuBar;
    }

    private String toSqlDateString(String input) {
        if (input == null || input.trim().isEmpty()) return null;
        String s = input.trim().replace('/', '-');
        try {
            return LocalDate.parse(s, UI_DATE_FMT).format(SQL_DATE_FMT);
        } catch (Exception ex1) {
            try {
                return LocalDate.parse(s, SQL_DATE_FMT).format(SQL_DATE_FMT);
            } catch (Exception ex2) {
                return null;
            }
        }
    }

    private String toUiDateString(String dbDate) {
        if (dbDate == null || dbDate.trim().isEmpty()) return "";
        String s = dbDate.trim();
        if (s.length() >= 10) s = s.substring(0, 10);
        s = s.replace('/', '-');
        try {
            return LocalDate.parse(s, SQL_DATE_FMT).format(UI_DATE_FMT);
        } catch (Exception ex1) {
            try {
                return LocalDate.parse(s, UI_DATE_FMT).format(UI_DATE_FMT);
            } catch (Exception ex2) {
                return dbDate;
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SuKienView(null).setVisible(true));
    }
}
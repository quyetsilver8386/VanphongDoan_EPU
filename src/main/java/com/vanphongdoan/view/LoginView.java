package com.vanphongdoan.view;

import com.vanphongdoan.dao.NhanSuDAO;
import com.vanphongdoan.model.NhanSu;
import com.vanphongdoan.view.admin.NhanSuView;
import com.vanphongdoan.view.user.DashboardView;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.File;
import java.net.URL;

public class LoginView extends JFrame implements ActionListener {

    private JTextField txtTenDangNhap;
    private JPasswordField txtMatKhau;
    private JCheckBox chkHienMatKhau;
    private JButton btnDangNhap;
    private JButton btnThoat;
    private JLabel lblImage;

    private NhanSuDAO nhanSuDAO = new NhanSuDAO();

    // Bảng màu đồng bộ với hệ thống quản lý Văn phòng Đoàn EPU
    private static final Color LEFT_BG     = new Color(11, 34, 92);
    private static final Color RIGHT_BG    = new Color(241, 245, 249);
    private static final Color TEXT_YELLOW = new Color(255, 215, 0);
    private static final Color TITLE_BLUE  = new Color(0, 82, 155);
    private static final Color BTN_BLUE    = new Color(0, 102, 204);

    public LoginView() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {}

        setTitle("ĐĂNG NHẬP - HỆ THỐNG QUẢN LÝ VĂN PHÒNG ĐOÀN EPU");
        setSize(830, 510);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);
        setLayout(new BorderLayout());

        initUI();
    }

    private void initUI() {
        // ==================== 1. PANEL BANNER BÊN TRÁI ====================
        JPanel pnlLeftBanner = new JPanel(new GridBagLayout());
        pnlLeftBanner.setBackground(LEFT_BG);
        pnlLeftBanner.setPreferredSize(new Dimension(350, 0));
        pnlLeftBanner.setBorder(new EmptyBorder(24, 24, 24, 24));

        GridBagConstraints lgbc = new GridBagConstraints();
        lgbc.gridx = 0;
        lgbc.anchor = GridBagConstraints.CENTER;

        JLabel lblDoan = new JLabel("ĐOÀN TNCS HỒ CHÍ MINH", SwingConstants.CENTER);
        lblDoan.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblDoan.setForeground(TEXT_YELLOW);
        lgbc.gridy = 0;
        lgbc.insets = new Insets(0, 0, 5, 0);
        pnlLeftBanner.add(lblDoan, lgbc);

        JLabel lblSchool = new JLabel("TRƯỜNG ĐẠI HỌC ĐIỆN LỰC", SwingConstants.CENTER);
        lblSchool.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblSchool.setForeground(Color.WHITE);
        lgbc.gridy = 1;
        lgbc.insets = new Insets(0, 0, 4, 0);
        pnlLeftBanner.add(lblSchool, lgbc);

        JLabel lblSub = new JLabel("VĂN PHÒNG ĐOÀN THANH NIÊN", SwingConstants.CENTER);
        lblSub.setFont(new Font("Segoe UI", Font.ITALIC, 13));
        lblSub.setForeground(new Color(210, 228, 250));
        lgbc.gridy = 2;
        lgbc.insets = new Insets(0, 0, 20, 0);
        pnlLeftBanner.add(lblSub, lgbc);

        // Khung Logo đồng màu nền navy kèm viền mảnh
        lblImage = new JLabel();
        lblImage.setHorizontalAlignment(SwingConstants.CENTER);
        lblImage.setPreferredSize(new Dimension(138, 138));
        lblImage.setBorder(BorderFactory.createLineBorder(new Color(45, 85, 160), 1));
        loadCustomImage();
        lgbc.gridy = 3;
        lgbc.insets = new Insets(0, 0, 20, 0);
        pnlLeftBanner.add(lblImage, lgbc);

        // Đường kẻ phân tách
        JPanel divider = new JPanel();
        divider.setPreferredSize(new Dimension(250, 1));
        divider.setBackground(new Color(55, 95, 165));
        lgbc.gridy = 4;
        lgbc.insets = new Insets(0, 0, 18, 0);
        pnlLeftBanner.add(divider, lgbc);

        JLabel lblSystemHeading = new JLabel("HỆ THỐNG ĐIỀU HÀNH TÁC NGHIỆP", SwingConstants.CENTER);
        lblSystemHeading.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblSystemHeading.setForeground(TEXT_YELLOW);
        lgbc.gridy = 5;
        lgbc.insets = new Insets(0, 0, 10, 0);
        pnlLeftBanner.add(lblSystemHeading, lgbc);

        String featureHtml = "<html>"
                + "<table cellpadding='4' cellspacing='0' style='font-family: Segoe UI, Arial;'>"
                + "  <tr>"
                + "    <td width='18' align='center' style='color: #FFFFFF; font-size: 13px;'>•</td>"
                + "    <td style='font-size: 13px; color: #EAF3FF;'>Quản lý Lịch trực văn phòng</td>"
                + "  </tr>"
                + "  <tr>"
                + "    <td width='18' align='center' style='color: #FFFFFF; font-size: 13px;'>•</td>"
                + "    <td style='font-size: 13px; color: #EAF3FF;'>Điều phối Sự kiện &amp; Phong trào</td>"
                + "  </tr>"
                + "  <tr>"
                + "    <td width='18' align='center' style='color: #FFFFFF; font-size: 13px;'>•</td>"
                + "    <td style='font-size: 13px; color: #EAF3FF;'>Quản lý Nhiệm vụ Truyền thông</td>"
                + "  </tr>"
                + "</table>"
                + "</html>";

        JLabel lblFeatures = new JLabel(featureHtml);
        lgbc.gridy = 6;
        lgbc.insets = new Insets(0, 0, 0, 0);
        pnlLeftBanner.add(lblFeatures, lgbc);

        add(pnlLeftBanner, BorderLayout.WEST);

        // ==================== 2. PANEL ĐĂNG NHẬP BÊN PHẢI (PHONG CÁCH NIMBUS) ====================
        JPanel pnlRight = new JPanel(new BorderLayout());
        pnlRight.setBackground(RIGHT_BG);
        pnlRight.setBorder(new EmptyBorder(28, 42, 18, 42));

        // Tiêu đề phía trên
        JPanel pnlTitleBox = new JPanel(new GridLayout(2, 1, 0, 4));
        pnlTitleBox.setOpaque(false);
        pnlTitleBox.setBorder(new EmptyBorder(4, 0, 16, 0));

        JLabel lblLogin = new JLabel("ĐĂNG NHẬP HỆ THỐNG", SwingConstants.CENTER);
        lblLogin.setFont(new Font("Segoe UI", Font.BOLD, 21));
        lblLogin.setForeground(TITLE_BLUE);

        JLabel lblHint = new JLabel("Vui lòng nhập tài khoản được cấp để truy cập phần mềm", SwingConstants.CENTER);
        lblHint.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblHint.setForeground(new Color(100, 116, 139));

        pnlTitleBox.add(lblLogin);
        pnlTitleBox.add(lblHint);
        pnlRight.add(pnlTitleBox, BorderLayout.NORTH);

        // Khung thẻ thông tin đăng nhập chuẩn TitledBorder + EtchedBorder
        JPanel pnlCard = new JPanel(new GridBagLayout());
        pnlCard.setBackground(Color.WHITE);
        pnlCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createEtchedBorder(),
                        "Thông tin tài khoản",
                        TitledBorder.LEFT,
                        TitledBorder.TOP,
                        new Font("Segoe UI", Font.BOLD, 12),
                        new Color(30, 50, 80)
                ),
                new EmptyBorder(16, 22, 18, 22)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel lblUserTag = new JLabel("Tên đăng nhập / Mã SV:");
        lblUserTag.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblUserTag.setForeground(new Color(30, 41, 59));
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 6, 0);
        pnlCard.add(lblUserTag, gbc);

        txtTenDangNhap = new JTextField();
        txtTenDangNhap.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtTenDangNhap.setPreferredSize(new Dimension(310, 34));
        txtTenDangNhap.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    txtMatKhau.requestFocusInWindow();
                }
            }
        });
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 14, 0);
        pnlCard.add(txtTenDangNhap, gbc);

        JLabel lblPassTag = new JLabel("Mật khẩu:");
        lblPassTag.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblPassTag.setForeground(new Color(30, 41, 59));
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 6, 0);
        pnlCard.add(lblPassTag, gbc);

        txtMatKhau = new JPasswordField();
        txtMatKhau.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtMatKhau.setPreferredSize(new Dimension(310, 34));
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 10, 0);
        pnlCard.add(txtMatKhau, gbc);

        chkHienMatKhau = new JCheckBox("Hiển thị mật khẩu");
        chkHienMatKhau.setOpaque(false);
        chkHienMatKhau.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        chkHienMatKhau.setForeground(new Color(51, 65, 85));
        chkHienMatKhau.setFocusPainted(false);
        chkHienMatKhau.addActionListener(e -> {
            if (chkHienMatKhau.isSelected()) {
                txtMatKhau.setEchoChar((char) 0);
            } else {
                txtMatKhau.setEchoChar('•');
            }
        });
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 18, 0);
        pnlCard.add(chkHienMatKhau, gbc);

        // Hàng 2 nút chuẩn Nimbus
        JPanel pnlButtons = new JPanel(new GridLayout(1, 2, 14, 0));
        pnlButtons.setOpaque(false);

        btnDangNhap = new JButton("Đăng nhập");
        btnDangNhap.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnDangNhap.setBackground(BTN_BLUE);
        btnDangNhap.setForeground(Color.WHITE);
        btnDangNhap.setPreferredSize(new Dimension(0, 36));
        btnDangNhap.setFocusPainted(false);
        btnDangNhap.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btnThoat = new JButton("Thoát");
        btnThoat.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnThoat.setPreferredSize(new Dimension(0, 36));
        btnThoat.setFocusPainted(false);
        btnThoat.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btnDangNhap.addActionListener(this);
        btnThoat.addActionListener(this);

        pnlButtons.add(btnDangNhap);
        pnlButtons.add(btnThoat);

        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 0, 0);
        pnlCard.add(pnlButtons, gbc);

        // Căn giữa thẻ form theo chiều dọc
        JPanel pnlCenterWrap = new JPanel(new GridBagLayout());
        pnlCenterWrap.setOpaque(false);
        pnlCenterWrap.add(pnlCard);
        pnlRight.add(pnlCenterWrap, BorderLayout.CENTER);

        // Chân trang
        JLabel lblFooter = new JLabel("© Văn phòng Đoàn Trường Đại học Điện lực - EPU", SwingConstants.CENTER);
        lblFooter.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblFooter.setForeground(new Color(100, 116, 139));
        lblFooter.setBorder(new EmptyBorder(12, 0, 0, 0));
        pnlRight.add(lblFooter, BorderLayout.SOUTH);

        add(pnlRight, BorderLayout.CENTER);

        // Nhấn Enter ở bất kỳ đâu sẽ kích hoạt nút Đăng nhập
        getRootPane().setDefaultButton(btnDangNhap);
    }

    private void loadCustomImage() {
        ImageIcon icon = null;
        try {
            URL imgUrl = getClass().getResource("/logo.png");
            if (imgUrl != null) {
                icon = new ImageIcon(imgUrl);
            } else {
                File file = new File("logo.png");
                if (file.exists()) {
                    icon = new ImageIcon("logo.png");
                }
            }

            if (icon != null) {
                Image img = icon.getImage().getScaledInstance(136, 136, Image.SCALE_SMOOTH);
                lblImage.setIcon(new ImageIcon(img));
            } else {
                lblImage.setText("★ EPU Đoàn ★");
                lblImage.setFont(new Font("Segoe UI", Font.BOLD, 15));
                lblImage.setForeground(TEXT_YELLOW);
                lblImage.setBorder(BorderFactory.createDashedBorder(TEXT_YELLOW, 1, 4, 2, true));
            }
        } catch (Exception e) {
            lblImage.setText("");
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnThoat) {
            System.exit(0);
        } else if (e.getSource() == btnDangNhap) {
            xuLyDangNhap();
        }
    }

    private void xuLyDangNhap() {
        String username = txtTenDangNhap.getText().trim();
        String password = new String(txtMatKhau.getPassword()).trim();

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        btnDangNhap.setEnabled(false);

        new Thread(() -> {
            try {
                NhanSu user = nhanSuDAO.checkLogin(username, password);

                SwingUtilities.invokeLater(() -> {
                    setCursor(Cursor.getDefaultCursor());
                    btnDangNhap.setEnabled(true);

                    if (user == null) {
                        JOptionPane.showMessageDialog(this, "Tên đăng nhập hoặc mật khẩu không chính xác!", "Lỗi đăng nhập", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    if (!user.isTrangThai()) {
                        JOptionPane.showMessageDialog(this, "Tài khoản của bạn đang bị TẠM KHÓA!\nVui lòng liên hệ Admin Văn phòng Đoàn.", "Khóa tài khoản", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    JOptionPane.showMessageDialog(this, "Đăng nhập thành công!\nXin chào: " + user.getHoTen());
                    this.dispose();

                    if (user.getIdVaiTro() == 1 || user.getIdVaiTro() == 2) {
                        new NhanSuView(user).setVisible(true);
                    } else {
                        new DashboardView(user).setVisible(true);
                    }
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    setCursor(Cursor.getDefaultCursor());
                    btnDangNhap.setEnabled(true);
                    JOptionPane.showMessageDialog(this, "Không thể kết nối CSDL: " + ex.getMessage(), "Lỗi kết nối", JOptionPane.ERROR_MESSAGE);
                });
                ex.printStackTrace();
            }
        }).start();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginView().setVisible(true));
    }
}
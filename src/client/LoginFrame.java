package client;

import java.awt.Color;
import java.awt.Font;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

public class LoginFrame extends JFrame {
    private static final Color BG_COLOR = new Color(243, 248, 236);
    private static final Color HEADER_BG_COLOR = new Color(224, 239, 198);
    private static final Color ACCENT_TEXT_COLOR = new Color(56, 102, 38);

    LoginFrame(Client client) {
        setTitle("파파야톡 - 로그인");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(270, 270);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel cPane = new JPanel();
        cPane.setLayout(null);
        cPane.setBackground(BG_COLOR);
        setContentPane(cPane);

        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(null);
        headerPanel.setBackground(HEADER_BG_COLOR);
        headerPanel.setBounds(0, 0, 270, 44);
        cPane.add(headerPanel);

        JLabel titleLabel = new JLabel("파파야톡", SwingConstants.CENTER);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 16f));
        titleLabel.setForeground(ACCENT_TEXT_COLOR);
        titleLabel.setBounds(0, 8, 254, 28);
        headerPanel.add(titleLabel);

        JLabel idLabel = new JLabel("아이디");
        idLabel.setBounds(22, 60, 70, 30);
        cPane.add(idLabel);

        JTextField idText = new JTextField();
        idText.setBounds(92, 60, 140, 30);
        cPane.add(idText);

        JLabel pwLabel = new JLabel("비밀번호");
        pwLabel.setBounds(22, 100, 70, 30);
        cPane.add(pwLabel);

        JPasswordField pwText = new JPasswordField();
        pwText.setBounds(92, 100, 140, 30);
        cPane.add(pwText);

        JButton loginBtn = new JButton("로그인");
        loginBtn.setBounds(22, 148, 210, 30);
        cPane.add(loginBtn);

        JButton signupBtn = new JButton("회원가입");
        signupBtn.setBounds(22, 184, 210, 30);
        cPane.add(signupBtn);

        Runnable submitLogin = () -> {
            String id = idText.getText();
            String pw = new String(pwText.getPassword());
            client.send("/login", id, pw);
        };

        loginBtn.addActionListener(e -> submitLogin.run());
        idText.addActionListener(e -> pwText.requestFocusInWindow());
        pwText.addActionListener(e -> submitLogin.run());

        signupBtn.addActionListener(e -> {
            client.signupDialog = new SignupDialog(client, this);
            client.signupDialog.setVisible(true);
        });
    }
}

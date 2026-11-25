package client;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

public class LoginFrame extends JFrame {
    LoginFrame(Client client) {
        setTitle("로그인");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(260, 230);
        setLocationRelativeTo(null);

        JPanel cPane = new JPanel();
        cPane.setLayout(null);
        setContentPane(cPane);

        JLabel idLabel = new JLabel("아이디");
        idLabel.setBounds(20, 20, 70, 30);
        cPane.add(idLabel);

        JTextField idText = new JTextField();
        idText.setBounds(90, 20, 130, 30);
        cPane.add(idText);

        JLabel pwLabel = new JLabel("비밀번호");
        pwLabel.setBounds(20, 60, 70, 30);
        cPane.add(pwLabel);

        JPasswordField pwText = new JPasswordField();
        pwText.setBounds(90, 60, 130, 30);
        cPane.add(pwText);

        JButton loginBtn = new JButton("로그인");
        loginBtn.setBounds(20, 110, 200, 30);
        cPane.add(loginBtn);

        JButton signupBtn = new JButton("회원가입");
        signupBtn.setBounds(20, 145, 200, 30);
        cPane.add(signupBtn);

        loginBtn.addActionListener(e -> {
            String id = idText.getText();
            String pw = new String(pwText.getPassword());
            client.send("/login", id, pw);
        });

        signupBtn.addActionListener(e -> {
            client.signupDialog = new SignupDialog(client, this);
            client.signupDialog.setVisible(true);
        });
    }
}

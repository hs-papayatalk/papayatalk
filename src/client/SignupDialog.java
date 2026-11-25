package client;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

public class SignupDialog extends JDialog {
    SignupDialog(Client client, JFrame owner) {
        super(owner, "회원가입", true);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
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

        JLabel nameLabel = new JLabel("이름");
        nameLabel.setBounds(20, 100, 70, 30);
        cPane.add(nameLabel);

        JTextField nameText = new JTextField();
        nameText.setBounds(90, 100, 130, 30);
        cPane.add(nameText);

        JButton signupBtn = new JButton("가입");
        signupBtn.setBounds(20, 145, 200, 30);
        cPane.add(signupBtn);

        signupBtn.addActionListener(e -> {
            String id = idText.getText();
            String pw = new String(pwText.getPassword());
            String name = nameText.getText();
            client.send("/signup", id, pw, name);
        });
    }
}

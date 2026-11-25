package client;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class MainFrame extends JFrame {
    MainFrame(Client client) {
        setTitle("파파야톡");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(300, 500);
        setLocationRelativeTo(null);

        JPanel cPane = new JPanel();
        cPane.setLayout(null);
        setContentPane(cPane);

        JLabel nameLabel = new JLabel(client.name + "님 환영합니다!");
        nameLabel.setBounds(20, 20, 260, 30);
        cPane.add(nameLabel);
    }
}

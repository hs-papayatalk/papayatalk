package client;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

public class MainFrame extends JFrame {
    DefaultListModel<String> friendModel = new DefaultListModel<>();
    DefaultListModel<String> requestModel = new DefaultListModel<>();

    MainFrame(Client client) {
        setTitle("파파야톡");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(300, 500);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel cPane = new JPanel();
        cPane.setLayout(null);
        setContentPane(cPane);

        JLabel nameLabel =
                new JLabel(client.name + "님 환영합니다!");
        nameLabel.setBounds(20, 10, 240, 30);
        cPane.add(nameLabel);

        JLabel friendLabel = new JLabel("친구 목록");
        friendLabel.setBounds(20, 40, 240, 30);
        cPane.add(friendLabel);

        JList<String> friendList = new JList<>(friendModel);
        JScrollPane friendScroll = new JScrollPane(friendList);
        friendScroll.setBounds(20, 70, 240, 130);
        cPane.add(friendScroll);

        JTextField idText = new JTextField();
        idText.setBounds(20, 210, 130, 30);
        cPane.add(idText);

        JButton searchBtn = new JButton("친구 검색");
        searchBtn.setBounds(160, 210, 100, 30);
        cPane.add(searchBtn);

        JLabel requestLabel = new JLabel("받은 친구 요청");
        requestLabel.setBounds(20, 250, 240, 30);
        cPane.add(requestLabel);

        JList<String> requestList = new JList<>(requestModel);
        requestList.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        JScrollPane requestScroll = new JScrollPane(requestList);
        requestScroll.setBounds(20, 280, 240, 110);
        cPane.add(requestScroll);

        JButton acceptBtn = new JButton("수락");
        acceptBtn.setBounds(20, 400, 115, 30);
        cPane.add(acceptBtn);

        JButton rejectBtn = new JButton("거절");
        rejectBtn.setBounds(145, 400, 115, 30);
        cPane.add(rejectBtn);

        searchBtn.addActionListener(e -> {
            client.openUserSearch(idText.getText());
        });

        idText.addActionListener(e -> {
            client.openUserSearch(idText.getText());
        });

        acceptBtn.addActionListener(e -> {
            String id = requestList.getSelectedValue();

            if (id == null) {
                JOptionPane.showMessageDialog(
                        this,
                        "수락할 친구 요청을 선택해 주세요.");
                return;
            }

            client.send("/friend_res", id, "accept");
        });

        rejectBtn.addActionListener(e -> {
            String id = requestList.getSelectedValue();

            if (id == null) {
                JOptionPane.showMessageDialog(
                        this,
                        "거절할 친구 요청을 선택해 주세요.");
                return;
            }

            client.send("/friend_res", id, "reject");
        });
    }
}
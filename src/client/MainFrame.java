package client;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

public class MainFrame extends JFrame {
    DefaultListModel<String> friendModel = new DefaultListModel<>();
    DefaultListModel<String> requestModel = new DefaultListModel<>();

    MainFrame(Client client) {
        setTitle("파파야톡");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(300, 500);
        setLocationRelativeTo(null);

        JPanel cPane = new JPanel();
        cPane.setLayout(null);
        setContentPane(cPane);

        JLabel nameLabel = new JLabel(client.name + "님 환영합니다!");
        nameLabel.setBounds(20, 10, 240, 30);
        cPane.add(nameLabel);

        JLabel friendLabel = new JLabel("친구 목록");
        friendLabel.setBounds(20, 40, 240, 30);
        cPane.add(friendLabel);

        JScrollPane friendScroll = new JScrollPane(new JList<>(friendModel));
        friendScroll.setBounds(20, 70, 240, 130);
        cPane.add(friendScroll);

        JTextField idText = new JTextField();
        idText.setBounds(20, 210, 130, 30);
        cPane.add(idText);

        JButton addBtn = new JButton("친구 추가");
        addBtn.setBounds(160, 210, 100, 30);
        cPane.add(addBtn);

        JLabel requestLabel = new JLabel("받은 친구 요청");
        requestLabel.setBounds(20, 250, 240, 30);
        cPane.add(requestLabel);

        JList<String> requestList = new JList<>(requestModel);
        JScrollPane requestScroll = new JScrollPane(requestList);
        requestScroll.setBounds(20, 280, 240, 110);
        cPane.add(requestScroll);

        JButton acceptBtn = new JButton("수락");
        acceptBtn.setBounds(20, 400, 115, 30);
        cPane.add(acceptBtn);

        JButton rejectBtn = new JButton("거절");
        rejectBtn.setBounds(145, 400, 115, 30);
        cPane.add(rejectBtn);

        addBtn.addActionListener(e -> {
            client.send("/friend_req", idText.getText());
            idText.setText("");
        });

        acceptBtn.addActionListener(e -> {
            String id = requestList.getSelectedValue();
            if (id != null) {
                client.send("/friend_res", id, "accept");
                requestModel.removeElement(id);
            }
        });

        rejectBtn.addActionListener(e -> {
            String id = requestList.getSelectedValue();
            if (id != null) {
                client.send("/friend_res", id, "reject");
                requestModel.removeElement(id);
            }
        });
    }
}

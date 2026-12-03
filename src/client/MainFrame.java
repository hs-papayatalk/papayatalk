package client;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.Map;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

public class MainFrame extends JFrame {
    Client client;
    DefaultListModel<String> friendModel = new DefaultListModel<>();
    DefaultListModel<String> requestModel = new DefaultListModel<>();
    DefaultListModel<String> roomModel = new DefaultListModel<>();
    ArrayList<String> roomIds = new ArrayList<>();

    MainFrame(Client client) {
        this.client = client;

        setTitle("파파야톡");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(560, 500);
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                client.quit();
                dispose();
                System.exit(0);
            }
        });

        JPanel cPane = new JPanel();
        cPane.setLayout(null);
        setContentPane(cPane);

        JLabel nameLabel = new JLabel(client.name + "님 환영합니다!");
        nameLabel.setBounds(20, 10, 240, 30);
        cPane.add(nameLabel);

        JLabel friendLabel = new JLabel("친구 목록");
        friendLabel.setBounds(20, 40, 160, 30);
        cPane.add(friendLabel);

        JButton delBtn = new JButton("삭제");
        delBtn.setBounds(190, 42, 70, 24);
        cPane.add(delBtn);

        JList<String> friendList = new JList<>(friendModel);
        JScrollPane friendScroll = new JScrollPane(friendList);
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

        // 오른쪽 영역: 채팅방 목록 및 방 만들기/입장
        JLabel roomLabel = new JLabel("채팅방 목록");
        roomLabel.setBounds(280, 40, 240, 30);
        cPane.add(roomLabel);

        JList<String> roomList = new JList<>(roomModel);
        JScrollPane roomScroll = new JScrollPane(roomList);
        roomScroll.setBounds(280, 70, 240, 320);
        cPane.add(roomScroll);

        JButton createRoomBtn = new JButton("방 만들기");
        createRoomBtn.setBounds(280, 400, 115, 30);
        cPane.add(createRoomBtn);

        JButton openRoomBtn = new JButton("입장");
        openRoomBtn.setBounds(405, 400, 115, 30);
        cPane.add(openRoomBtn);

        addBtn.addActionListener(e -> {
            client.send("/friend_req", idText.getText());
            idText.setText("");
        });

        delBtn.addActionListener(e -> {
            int idx = friendList.getSelectedIndex();
            if (idx < 0) {
                return;
            }
            ArrayList<String> ids = new ArrayList<>(client.friendMap.keySet());
            if (idx < ids.size()) {
                client.send("/friend_del", ids.get(idx));
            }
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

        createRoomBtn.addActionListener(e -> {
            if (client.friendMap.isEmpty()) {
                JOptionPane.showMessageDialog(this, "먼저 친구를 추가해 주세요.");
                return;
            }
            new CreateRoomDialog(client, this).setVisible(true);
        });

        openRoomBtn.addActionListener(e -> {
            int idx = roomList.getSelectedIndex();
            if (idx >= 0 && idx < roomIds.size()) {
                client.openRoom(roomIds.get(idx));
            }
        });

        roomList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int idx = roomList.getSelectedIndex();
                    if (idx >= 0 && idx < roomIds.size()) {
                        client.openRoom(roomIds.get(idx));
                    }
                }
            }
        });

        refreshRooms();
    }

    void refreshRooms() {
        roomModel.clear();
        roomIds.clear();
        for (Map.Entry<String, String> entry : client.roomTitles.entrySet()) {
            String roomId = entry.getKey();
            String title = entry.getValue();
            String last = client.roomLastMsg.get(roomId);
            String label = "[" + roomId + "] " + title;
            if (last != null) {
                label += " - " + last;
            }
            roomIds.add(roomId);
            roomModel.addElement(label);
        }
    }
}

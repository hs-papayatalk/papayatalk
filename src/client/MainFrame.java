package client;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.ListSelectionModel;

public class MainFrame extends JFrame {
    DefaultListModel<String> friendModel = new DefaultListModel<>();
    ArrayList<String> friendIds = new ArrayList<>();
    DefaultListModel<String> requestModel = new DefaultListModel<>();

    DefaultListModel<String> roomModel = new DefaultListModel<>();
    ArrayList<String> roomIds = new ArrayList<>();
    JTabbedPane tabs;
    JList<String> roomList;

    MainFrame(Client client) {
        setTitle("파파야톡");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(320, 530);
        setResizable(false);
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

        JLabel nameLabel =
                new JLabel(client.name + "님 환영합니다!");
        nameLabel.setBounds(20, 10, 265, 28);
        cPane.add(nameLabel);

        // 친구 화면과 채팅방 화면을 탭으로 나눠서 배치
        tabs = new JTabbedPane();
        tabs.setBounds(10, 42, 284, 438);
        cPane.add(tabs);

        JPanel friendPanel = new JPanel();
        friendPanel.setLayout(null);

        JLabel friendLabel = new JLabel("친구 목록");
        friendLabel.setBounds(14, 8, 100, 26);
        friendPanel.add(friendLabel);

        JButton addBtn = new JButton("추가");
        addBtn.setBounds(126, 9, 62, 24);
        friendPanel.add(addBtn);

        JButton delBtn = new JButton("삭제");
        delBtn.setBounds(196, 9, 62, 24);
        friendPanel.add(delBtn);

        JList<String> friendList = new JList<>(friendModel);
        friendList.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);
        JScrollPane friendScroll = new JScrollPane(friendList);
        friendScroll.setBounds(14, 40, 244, 155);
        friendPanel.add(friendScroll);

        JLabel requestLabel = new JLabel("받은 친구 요청");
        requestLabel.setBounds(14, 203, 244, 24);
        friendPanel.add(requestLabel);

        JList<String> requestList = new JList<>(requestModel);
        requestList.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        JScrollPane requestScroll = new JScrollPane(requestList);
        requestScroll.setBounds(14, 230, 244, 120);
        friendPanel.add(requestScroll);

        JButton acceptBtn = new JButton("수락");
        acceptBtn.setBounds(14, 360, 117, 30);
        friendPanel.add(acceptBtn);

        JButton rejectBtn = new JButton("거절");
        rejectBtn.setBounds(141, 360, 117, 30);
        friendPanel.add(rejectBtn);

        JPanel roomPanel = new JPanel();
        roomPanel.setLayout(null);

        JLabel roomLabel = new JLabel("채팅방 목록");
        roomLabel.setBounds(14, 8, 140, 26);
        roomPanel.add(roomLabel);

        JButton createRoomBtn = new JButton("방 만들기");
        createRoomBtn.setBounds(162, 9, 96, 26);
        roomPanel.add(createRoomBtn);

        roomList = new JList<>(roomModel);
        roomList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane roomScroll = new JScrollPane(roomList);
        roomScroll.setBounds(14, 42, 244, 308);
        roomPanel.add(roomScroll);

        JButton openRoomBtn = new JButton("방 정보 보기");
        openRoomBtn.setBounds(14, 360, 244, 30);
        roomPanel.add(openRoomBtn);

        tabs.addTab("친구", friendPanel);
        tabs.addTab("채팅방", roomPanel);

        addBtn.addActionListener(e -> {
            client.openUserSearch("");
        });

        delBtn.addActionListener(e -> {
            int idx = friendList.getSelectedIndex();

            if (idx < 0 || idx >= friendIds.size()) {
                JOptionPane.showMessageDialog(
                        this,
                        "삭제할 친구를 선택해 주세요.");
                return;
            }

            int ok = JOptionPane.showConfirmDialog(
                    this,
                    "선택한 친구를 삭제할까요?",
                    "친구 삭제",
                    JOptionPane.YES_NO_OPTION);

            if (ok == JOptionPane.YES_OPTION) {
                client.send("/friend_del", friendIds.get(idx));
            }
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

        createRoomBtn.addActionListener(e -> {
            client.openCreateRoom();
        });

        openRoomBtn.addActionListener(e -> {
            showSelectedRoomInfo(client);
        });

        roomList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showSelectedRoomInfo(client);
                }
            }
        });
    }

    // 서버에서 받은 채팅방 목록으로 화면 리스트를 다시 그림
    void refreshRoomList(LinkedHashMap<String, RoomItem> rooms) {
        String selectedRoomId = null;
        int idx = roomList.getSelectedIndex();
        if (idx >= 0 && idx < roomIds.size()) {
            selectedRoomId = roomIds.get(idx);
        }

        roomModel.clear();
        roomIds.clear();

        int restoreIdx = -1;
        int i = 0;
        for (RoomItem room : rooms.values()) {
            roomIds.add(room.roomId);
            roomModel.addElement(room.toListText());
            if (room.roomId.equals(selectedRoomId)) {
                restoreIdx = i;
            }
            i++;
        }

        if (restoreIdx >= 0) {
            roomList.setSelectedIndex(restoreIdx);
        }
    }

    void showRoomTab() {
        tabs.setSelectedIndex(1);
    }

    // 선택한 채팅방의 번호·제목·참여자를 팝업으로 확인 (추후 채팅창 열기로 연결)
    private void showSelectedRoomInfo(Client client) {
        int idx = roomList.getSelectedIndex();
        if (idx < 0 || idx >= roomIds.size()) {
            JOptionPane.showMessageDialog(
                    this,
                    "확인할 채팅방을 선택해 주세요.");
            return;
        }

        RoomItem room = client.rooms.get(roomIds.get(idx));
        if (room == null) {
            return;
        }

        JOptionPane.showMessageDialog(
                this,
                "방 번호: " + room.roomId
                        + "\n방 제목: " + room.title
                        + "\n참여자 (" + room.memberIds.size() + "명): " + room.getMemberSummary(),
                "채팅방 정보",
                JOptionPane.INFORMATION_MESSAGE);
    }
}
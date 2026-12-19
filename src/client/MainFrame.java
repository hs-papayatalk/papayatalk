package client;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;

public class MainFrame extends JFrame {
    private static final Color BG_COLOR = new Color(243, 248, 236);
    private static final Color HEADER_BG_COLOR = new Color(224, 239, 198);
    private static final Color BORDER_COLOR = new Color(202, 218, 184);
    private static final Color ACCENT_TEXT_COLOR = new Color(56, 102, 38);
    private static final Color BADGE_BG_COLOR = new Color(214, 118, 28);

    DefaultListModel<String> friendModel = new DefaultListModel<>();
    ArrayList<String> friendIds = new ArrayList<>();
    DefaultListModel<String> requestModel = new DefaultListModel<>();

    DefaultListModel<RoomItem> roomModel = new DefaultListModel<>();
    ArrayList<String> roomIds = new ArrayList<>();
    JTabbedPane tabs;
    JList<RoomItem> roomList;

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
        cPane.setBackground(BG_COLOR);
        setContentPane(cPane);

        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(null);
        headerPanel.setBackground(HEADER_BG_COLOR);
        headerPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
        headerPanel.setBounds(0, 0, 320, 40);
        cPane.add(headerPanel);

        JLabel nameLabel =
                new JLabel(client.name);
        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD, 13f));
        nameLabel.setForeground(ACCENT_TEXT_COLOR);
        nameLabel.setBounds(14, 6, 196, 28);
        headerPanel.add(nameLabel);

        JButton logoutBtn = new JButton("로그아웃");
        logoutBtn.setBounds(216, 7, 78, 26);
        logoutBtn.setFocusable(false);
        headerPanel.add(logoutBtn);

        // 친구 화면과 채팅방 화면을 탭으로 나눠서 배치
        tabs = new JTabbedPane();
        tabs.setBounds(10, 48, 284, 434);
        cPane.add(tabs);

        JPanel friendPanel = new JPanel();
        friendPanel.setLayout(null);
        friendPanel.setBackground(BG_COLOR);

        JLabel friendLabel = new JLabel("친구 목록");
        friendLabel.setBounds(14, 8, 96, 26);
        friendPanel.add(friendLabel);

        JButton addBtn = new JButton("추가");
        addBtn.setBounds(120, 8, 66, 26);
        addBtn.setFocusable(false);
        friendPanel.add(addBtn);

        JButton delBtn = new JButton("삭제");
        delBtn.setBounds(192, 8, 66, 26);
        delBtn.setFocusable(false);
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
        acceptBtn.setFocusable(false);
        friendPanel.add(acceptBtn);

        JButton rejectBtn = new JButton("거절");
        rejectBtn.setBounds(141, 360, 117, 30);
        rejectBtn.setFocusable(false);
        friendPanel.add(rejectBtn);

        JPanel roomPanel = new JPanel();
        roomPanel.setLayout(null);
        roomPanel.setBackground(BG_COLOR);

        JLabel roomLabel = new JLabel("채팅방 목록");
        roomLabel.setBounds(14, 8, 134, 26);
        roomPanel.add(roomLabel);

        JButton createRoomBtn = new JButton("방 만들기");
        createRoomBtn.setBounds(156, 8, 102, 26);
        createRoomBtn.setFocusable(false);
        roomPanel.add(createRoomBtn);

        roomList = new JList<>(roomModel);
        roomList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        roomList.setCellRenderer(new RoomCellRenderer());
        JScrollPane roomScroll = new JScrollPane(roomList);
        roomScroll.setBounds(14, 42, 244, 308);
        roomPanel.add(roomScroll);

        JButton openRoomBtn = new JButton("채팅방 열기");
        openRoomBtn.setBounds(14, 360, 244, 30);
        openRoomBtn.setFocusable(false);
        roomPanel.add(openRoomBtn);

        tabs.addTab("친구", friendPanel);
        tabs.addTab("채팅방", roomPanel);

        logoutBtn.addActionListener(e -> {
            int ok = JOptionPane.showConfirmDialog(
                    this,
                    "로그아웃하고 로그인 화면으로 돌아갈까요?",
                    "로그아웃",
                    JOptionPane.YES_NO_OPTION);

            if (ok == JOptionPane.YES_OPTION) {
                client.logout();
            }
        });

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
            openSelectedRoom(client);
        });

        roomList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openSelectedRoom(client);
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
            roomModel.addElement(room);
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

    // 선택한 채팅방 창 열기
    private void openSelectedRoom(Client client) {
        int idx = roomList.getSelectedIndex();
        if (idx < 0 || idx >= roomIds.size()) {
            JOptionPane.showMessageDialog(
                    this,
                    "열 채팅방을 선택해 주세요.");
            return;
        }

        client.openChatRoom(roomIds.get(idx));
    }

    // 채팅방 목록 각 줄을 "제목+미리보기(왼쪽) / 호박빛 안 읽은 수 배지(오른쪽)"로 그리는 렌더러
    private static class RoomCellRenderer extends JPanel implements ListCellRenderer<RoomItem> {
        private final JLabel titleLabel = new JLabel();
        private final JLabel previewLabel = new JLabel();
        private final JLabel badgeLabel = new JLabel("", SwingConstants.CENTER);

        RoomCellRenderer() {
            setLayout(new BorderLayout(8, 0));
            setOpaque(true);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(232, 238, 224)),
                    BorderFactory.createEmptyBorder(6, 8, 6, 8)));

            JPanel leftPanel = new JPanel(new BorderLayout(0, 2));
            leftPanel.setOpaque(false);

            titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 12f));
            previewLabel.setFont(previewLabel.getFont().deriveFont(Font.PLAIN, 11f));
            leftPanel.add(titleLabel, BorderLayout.NORTH);
            leftPanel.add(previewLabel, BorderLayout.SOUTH);

            badgeLabel.setFont(badgeLabel.getFont().deriveFont(Font.BOLD, 11f));
            badgeLabel.setForeground(Color.WHITE);
            badgeLabel.setBackground(BADGE_BG_COLOR);
            badgeLabel.setOpaque(true);
            badgeLabel.setBorder(BorderFactory.createEmptyBorder(2, 7, 2, 7));

            JPanel rightWrap = new JPanel(new BorderLayout());
            rightWrap.setOpaque(false);
            rightWrap.add(badgeLabel, BorderLayout.CENTER);

            add(leftPanel, BorderLayout.CENTER);
            add(rightWrap, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends RoomItem> list, RoomItem room,
                int index, boolean isSelected, boolean cellHasFocus) {
            titleLabel.setText(room.title + " (" + room.memberIds.size() + "명)");

            String preview = room.lastMessage == null ? "" : room.lastMessage;
            if (preview.length() > 18) {
                preview = preview.substring(0, 18) + "...";
            }
            previewLabel.setText(preview.isEmpty() ? "대화 없음" : preview);

            if (room.unreadCount > 0) {
                badgeLabel.setText(room.unreadCount > 99 ? "99+" : String.valueOf(room.unreadCount));
                badgeLabel.setVisible(true);
            } else {
                badgeLabel.setVisible(false);
            }

            if (isSelected) {
                setBackground(HEADER_BG_COLOR);
                titleLabel.setForeground(new Color(34, 54, 24));
                previewLabel.setForeground(new Color(70, 88, 62));
            } else {
                setBackground(Color.WHITE);
                titleLabel.setForeground(new Color(35, 35, 35));
                previewLabel.setForeground(Color.GRAY);
            }

            return this;
        }
    }
}
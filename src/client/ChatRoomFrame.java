package client;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.HashMap;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

public class ChatRoomFrame extends JFrame {
    Client client;
    String roomId;

    JLabel memberLabel = new JLabel();
    DefaultListModel<String> chatModel = new DefaultListModel<>();
    JList<String> chatList = new JList<>(chatModel);
    JTextField inputText = new JTextField();

    // 메시지 ID별 읽음 카운트를 O(1)로 갱신하기 위한 목록 및 인덱스 맵
    ArrayList<MsgRow> rows = new ArrayList<>();
    HashMap<Integer, Integer> idToIndex = new HashMap<>();

    static class MsgRow {
        int id;
        String type;
        String sender;
        String time;
        int unread;
        String content;

        MsgRow(int id, String type, String sender, String time, int unread, String content) {
            this.id = id;
            this.type = type;
            this.sender = sender;
            this.time = time;
            this.unread = unread;
            this.content = content;
        }

        String format() {
            if (type.equals("sys")) {
                return "--- " + content + " (" + time + ") ---";
            }
            String line = "[" + sender + "] " + content + "  (" + time + ")";
            if (unread > 0) {
                line += "  [" + unread + "]";
            }
            return line;
        }
    }

    ChatRoomFrame(Client client, String roomId, String title, String members) {
        this.client = client;
        this.roomId = roomId;

        setTitle("[" + roomId + "] " + title);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(420, 500);
        setLocationRelativeTo(client.mainFrame);

        // 단순 창 닫기는 방 영구 퇴장(/leave)과 구분해 열린 창 맵에서만 제거
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                client.roomFrames.remove(roomId);
            }
        });

        JPanel cPane = new JPanel(new BorderLayout(0, 6));
        setContentPane(cPane);

        // 상단: 참여자 목록, 초대, 방 나가기
        JPanel topPanel = new JPanel(new BorderLayout(6, 0));
        memberLabel.setText(" 참여자: " + members);
        topPanel.add(memberLabel, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 2));
        JButton inviteBtn = new JButton("초대");
        JButton leaveBtn = new JButton("나가기");
        actionPanel.add(inviteBtn);
        actionPanel.add(leaveBtn);
        topPanel.add(actionPanel, BorderLayout.EAST);
        cPane.add(topPanel, BorderLayout.NORTH);

        // 중앙: 채팅 메시지 표시 영역
        cPane.add(new JScrollPane(chatList), BorderLayout.CENTER);

        // 하단: 입력창 + 전송 버튼
        JPanel bottomPanel = new JPanel(new BorderLayout(6, 0));
        JButton sendBtn = new JButton("전송");
        bottomPanel.add(inputText, BorderLayout.CENTER);
        bottomPanel.add(sendBtn, BorderLayout.EAST);
        cPane.add(bottomPanel, BorderLayout.SOUTH);

        Runnable sendAction = () -> {
            String text = inputText.getText().trim();
            if (text.isEmpty()) {
                return;
            }
            client.send("/chat", roomId, "text", text);
            inputText.setText("");
            inputText.requestFocus();
        };
        sendBtn.addActionListener(e -> sendAction.run());
        inputText.addActionListener(e -> sendAction.run());

        inviteBtn.addActionListener(e -> {
            String targetId = JOptionPane.showInputDialog(this, "초대할 사용자 아이디를 입력하세요:");
            if (targetId != null && !targetId.trim().isEmpty()) {
                client.send("/invite", roomId, targetId.trim());
            }
        });

        leaveBtn.addActionListener(e -> {
            int ok = JOptionPane.showConfirmDialog(this, "채팅방을 영구적으로 나가시겠습니까?", "방 나가기", JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                client.send("/leave", roomId);
            }
        });
    }

    void updateHeader(String title, String members) {
        setTitle("[" + roomId + "] " + title);
        memberLabel.setText(" 참여자: " + members);
    }

    void appendMessage(int msgId, String type, String sender, String time, int unread, String content) {
        // 과거 기록과 실시간 수신이 겹쳐도 중복 추가 방지
        if (idToIndex.containsKey(msgId)) {
            updateUnread(msgId, unread);
            return;
        }
        MsgRow row = new MsgRow(msgId, type, sender, time, unread, content);
        int idx = rows.size();
        rows.add(row);
        idToIndex.put(msgId, idx);
        chatModel.addElement(row.format());
        chatList.ensureIndexIsVisible(idx);
    }

    void updateUnread(int msgId, int unread) {
        Integer idx = idToIndex.get(msgId);
        if (idx == null) {
            return;
        }
        MsgRow row = rows.get(idx);
        row.unread = unread;
        chatModel.set(idx, row.format());
    }
}

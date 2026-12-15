package client;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.HashSet;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

// 채팅방 1개를 화면에 띄워 대화를 주고받는 창
public class ChatRoomFrame extends JFrame {
    private static final Color BG_COLOR = new Color(235, 242, 248);
    private static final Color MY_BUBBLE_COLOR = new Color(255, 240, 140);
    private static final Color OTHER_BUBBLE_COLOR = Color.WHITE;

    final Client client;
    final String roomId;

    private final JLabel titleLabel = new JLabel();
    private final JLabel membersLabel = new JLabel();
    private final JLabel gameStatusLabel = new JLabel(" ");
    private Timer gameTimer;
    private int gameRemainingSeconds;

    // 추후 초대·나가기(2단계)와 게임·이모티콘·이미지(팀원 분담)를 바로 연결할 버튼 자리
    final JButton inviteBtn = new JButton("초대");
    final JButton leaveBtn = new JButton("나가기");
    final JButton gameBtn = new JButton("게임");
    final JButton emojiBtn = new JButton("이모티콘");
    final JButton imageBtn = new JButton("이미지");

    private final JPanel messagePanel = new JPanel();
    private final JScrollPane scrollPane;
    // 메시지 번호별 안 읽은 사람 수 라벨을 기억해 두고, /read_update가 오면 바로 갱신
    private final HashMap<Integer, JLabel> unreadLabels = new HashMap<>();
    // 과거 기록과 실시간 메시지가 겹쳐 같은 메시지가 두 번 출력되지 않게 출력한 번호 기억
    private final HashSet<Integer> shownMsgIds = new HashSet<>();

    private final JTextField inputField = new JTextField();
    private final JButton sendBtn = new JButton("전송");

    public ChatRoomFrame(Client client, RoomItem room) {
        this.client = client;
        this.roomId = room.roomId;

        setSize(420, 540);
        setMinimumSize(new Dimension(360, 440));
        // 창 X 버튼은 화면만 닫고 방에서 영구 퇴장하지 않음
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(client.mainFrame);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (gameTimer != null) {
                    gameTimer.stop();
                }
                client.onChatRoomClosed(roomId);
            }
        });

        setLayout(new BorderLayout());

        // 상단: 방 제목, 참여자 목록, 기능 버튼
        JPanel topPanel = new JPanel(new BorderLayout(8, 4));
        topPanel.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 14f));
        membersLabel.setFont(membersLabel.getFont().deriveFont(11f));
        membersLabel.setForeground(Color.DARK_GRAY);
        infoPanel.add(titleLabel);
        infoPanel.add(membersLabel);
        gameStatusLabel.setFont(gameStatusLabel.getFont().deriveFont(10f));
        gameStatusLabel.setForeground(new Color(70, 100, 140));
        infoPanel.add(gameStatusLabel);
        topPanel.add(infoPanel, BorderLayout.CENTER);

        JPanel topBtnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        topBtnPanel.add(inviteBtn);
        topBtnPanel.add(leaveBtn);
        topBtnPanel.add(gameBtn);
        topPanel.add(topBtnPanel, BorderLayout.EAST);

        add(topPanel, BorderLayout.NORTH);

        // 중앙: 메시지가 위에서 아래로 쌓이는 영역
        messagePanel.setLayout(new BoxLayout(messagePanel, BoxLayout.Y_AXIS));
        messagePanel.setBackground(BG_COLOR);
        messagePanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        scrollPane = new JScrollPane(messagePanel);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        // 하단: 미디어 버튼 자리 + 메시지 입력칸 + 전송 버튼
        JPanel bottomPanel = new JPanel(new BorderLayout(0, 4));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(6, 8, 8, 8));

        JPanel toolPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        emojiBtn.setEnabled(false);
        imageBtn.setEnabled(false);
        toolPanel.add(emojiBtn);
        toolPanel.add(imageBtn);
        bottomPanel.add(toolPanel, BorderLayout.NORTH);

        JPanel inputPanel = new JPanel(new BorderLayout(6, 0));
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendBtn, BorderLayout.EAST);
        bottomPanel.add(inputPanel, BorderLayout.CENTER);

        add(bottomPanel, BorderLayout.SOUTH);

        sendBtn.addActionListener(e -> sendTextMessage());
        inputField.addActionListener(e -> sendTextMessage());

        inviteBtn.addActionListener(e -> client.openInviteDialog(roomId));
        leaveBtn.addActionListener(e -> confirmLeaveRoom());
        gameBtn.addActionListener(e -> startMiniGame());

        updateRoomInfo(room);
    }

    // [게임] 버튼을 누르면 제한 시간을 입력해 서버에 게임 시작 요청
    private void startMiniGame() {
        String value = JOptionPane.showInputDialog(
                this,
                "게임 제한 시간을 초 단위로 입력하세요. (5~600초)",
                "30");

        if (value == null) {
            return;
        }

        int seconds;
        try {
            seconds = Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "시간은 숫자로 입력해 주세요.");
            return;
        }

        if (seconds < 5 || seconds > 600) {
            JOptionPane.showMessageDialog(this, "제한 시간은 5초부터 600초까지 입력할 수 있습니다.");
            return;
        }

        client.send("/game_start", roomId, seconds);
    }

    // 서버에서 READY 이벤트를 받으면 금칙어 제출 중임을 표시
    public void showGameReady(int seconds) {
        if (gameTimer != null) {
            gameTimer.stop();
        }

        gameBtn.setEnabled(false);
        gameStatusLabel.setText("금칙어 제출 중 · 제한 시간 " + seconds + "초");
    }

    // 모든 참여자가 금칙어를 제출하면 게임 타이머 시작
    // 게임 진행 중 채팅창을 다시 열었을 때 게임 버튼을 비활성화
    public void setGameActive() {
        gameBtn.setEnabled(false);
        gameStatusLabel.setText("금칙어 게임 진행 중");
    }

    public void showGameStart(int seconds, String wordList) {
        gameBtn.setEnabled(false);
        gameRemainingSeconds = seconds;
        gameStatusLabel.setText("게임 진행 중 · 남은 시간: " + gameRemainingSeconds + "초");

        if (gameTimer != null) {
            gameTimer.stop();
        }

        gameTimer = new Timer(1000, e -> {
            gameRemainingSeconds--;

            if (gameRemainingSeconds <= 0) {
                gameRemainingSeconds = 0;
                gameTimer.stop();
            }

            gameStatusLabel.setText("게임 진행 중 · 남은 시간: "
                    + gameRemainingSeconds + "초");
        });
        gameTimer.start();

        JOptionPane.showMessageDialog(
                this,
                "금칙어 게임이 시작되었습니다!\n금칙어: " + wordList
                        + "\n제한 시간: " + seconds + "초",
                "게임 시작",
                JOptionPane.INFORMATION_MESSAGE);
    }

    // 금칙어가 채팅에 입력되면 경고 표시
    public void showGameAlert(String message) {
        gameStatusLabel.setText("금칙어 사용 경고!");
        JOptionPane.showMessageDialog(
                this, message, "금칙어 경고", JOptionPane.WARNING_MESSAGE);
    }

    // 게임 결과를 표시하고 게임 버튼 다시 활성화
    public void showGameResult(String resultText) {
        if (gameTimer != null) {
            gameTimer.stop();
        }

        gameStatusLabel.setText("금칙어 게임 종료");
        gameBtn.setEnabled(true);

        JOptionPane.showMessageDialog(
                this, resultText, "금칙어 게임 결과", JOptionPane.INFORMATION_MESSAGE);
    }


    // [나가기] 버튼 클릭 시 확인 후 서버에 /leave(영구 퇴장) 전송
    private void confirmLeaveRoom() {
        int ok = JOptionPane.showConfirmDialog(
                this,
                "채팅방에서 완전히 나가시겠습니까?\n나가면 채팅방 목록에서 삭제됩니다.",
                "채팅방 나가기",
                JOptionPane.YES_NO_OPTION);

        if (ok == JOptionPane.YES_OPTION) {
            client.send("/leave", roomId);
        }
    }

    // 방 제목이나 참여자 목록이 바뀌었을 때 상단 표시 갱신
    public void updateRoomInfo(RoomItem room) {
        setTitle("파파야톡 - " + room.title);
        titleLabel.setText(room.title + " (" + room.memberIds.size() + "명)");
        membersLabel.setText(room.getMemberSummary());
    }

    // 입력칸의 텍스트를 서버로 /chat 전송
    private void sendTextMessage() {
        String text = inputField.getText();
        if (text.trim().isEmpty()) {
            return;
        }

        if (client.send("/chat", roomId, "text", text)) {
            inputField.setText("");
            inputField.requestFocusInWindow();
        }
    }

    // 서버에서 받은 메시지 한 줄을 화면 아래에 추가
    public void addMessage(String type, int msgId, String senderId, String senderName,
            String timestamp, int unreadCount, String data) {
        if (!shownMsgIds.add(msgId)) {
            return;
        }

        JPanel row;

        if ("sys".equals(type)) {
            row = createSystemRow(data);
        } else {
            boolean isMine = senderId.equals(client.id);
            row = createChatRow(isMine, msgId, senderName, timestamp, unreadCount, data);
        }

        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        messagePanel.add(row);
        messagePanel.revalidate();
        messagePanel.repaint();

        // 새 메시지가 추가되면 스크롤을 맨 아래로 이동
        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = scrollPane.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    // /read_update 수신 시 해당 메시지의 안 읽은 사람 수 숫자를 갱신 (0이면 빈칸)
    public void updateUnread(int msgId, int unreadCount) {
        JLabel label = unreadLabels.get(msgId);
        if (label != null) {
            label.setText(unreadCount > 0 ? String.valueOf(unreadCount) : "");
        }
    }

    // 입장·퇴장 등 시스템 안내 문구 한 줄 만들기
    private JPanel createSystemRow(String text) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 4));
        row.setOpaque(false);

        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(11f));
        label.setForeground(Color.DARK_GRAY);
        row.add(label);

        return row;
    }

    // 일반 채팅 메시지 한 줄(발신자 이름 + 말풍선 + 안 읽은 수 + 시각) 만들기
    private JPanel createChatRow(boolean isMine, int msgId, String senderName,
            String timestamp, int unreadCount, String data) {
        JPanel row = new JPanel(new FlowLayout(isMine ? FlowLayout.RIGHT : FlowLayout.LEFT, 6, 4));
        row.setOpaque(false);

        // 말풍선 텍스트 영역 (길면 자동 줄바꿈)
        JTextArea bubble = new JTextArea(data);
        bubble.setEditable(false);
        bubble.setOpaque(true);
        bubble.setBackground(isMine ? MY_BUBBLE_COLOR : OTHER_BUBBLE_COLOR);
        bubble.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200)),
                BorderFactory.createEmptyBorder(6, 9, 6, 9)));
        if (data.length() > 16) {
            bubble.setLineWrap(true);
            bubble.setWrapStyleWord(true);
            bubble.setSize(new Dimension(200, Short.MAX_VALUE));
        }

        // 안 읽은 수와 전송 시각을 묶은 작은 라벨 영역
        JPanel metaPanel = new JPanel();
        metaPanel.setLayout(new BoxLayout(metaPanel, BoxLayout.Y_AXIS));
        metaPanel.setOpaque(false);

        JLabel unreadLabel = new JLabel(unreadCount > 0 ? String.valueOf(unreadCount) : "");
        unreadLabel.setFont(unreadLabel.getFont().deriveFont(Font.BOLD, 10f));
        unreadLabel.setForeground(new Color(180, 120, 0));
        unreadLabels.put(msgId, unreadLabel);

        JLabel timeLabel = new JLabel(timestamp);
        timeLabel.setFont(timeLabel.getFont().deriveFont(10f));
        timeLabel.setForeground(Color.GRAY);

        metaPanel.add(unreadLabel);
        metaPanel.add(timeLabel);

        if (isMine) {
            // 내 메시지: 왼쪽에 메타 정보, 오른쪽에 노란 말풍선
            row.add(metaPanel);
            row.add(bubble);
        } else {
            // 상대 메시지: 위에 닉네임, 아래에 흰 말풍선 + 오른쪽 메타 정보
            JPanel bodyPanel = new JPanel(new BorderLayout(0, 2));
            bodyPanel.setOpaque(false);

            JLabel nameLabel = new JLabel(senderName);
            nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD, 11f));
            bodyPanel.add(nameLabel, BorderLayout.NORTH);

            JPanel bubbleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            bubbleRow.setOpaque(false);
            bubbleRow.add(bubble);
            bubbleRow.add(metaPanel);
            bodyPanel.add(bubbleRow, BorderLayout.CENTER);

            row.add(bodyPanel);
        }

        return row;
    }
}

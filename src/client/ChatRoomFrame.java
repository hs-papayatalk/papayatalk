package client;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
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
import javax.swing.filechooser.FileNameExtensionFilter;

// 채팅방 1개를 화면에 띄워 대화를 주고받는 창
public class ChatRoomFrame extends JFrame {
    // 파파야 테마 컬러: 안 익은 파파야의 연두색(배경·헤더·내 말풍선) + 익은 파파야의 호박빛(안 읽은 수)
    private static final Color BG_COLOR = new Color(243, 248, 236);
    private static final Color HEADER_BG_COLOR = new Color(224, 239, 198);
    private static final Color MY_BUBBLE_COLOR = new Color(218, 240, 178);
    private static final Color OTHER_BUBBLE_COLOR = Color.WHITE;
    private static final Color BORDER_COLOR = new Color(202, 218, 184);
    private static final Color SYS_BG_COLOR = new Color(222, 232, 210);
    private static final Color ALERT_BG_COLOR = new Color(255, 240, 222);
    private static final Color ALERT_BORDER_COLOR = new Color(235, 185, 130);
    private static final Color ALERT_TEXT_COLOR = new Color(175, 80, 10);
    private static final Color ACCENT_TEXT_COLOR = new Color(56, 102, 38);
    private static final Color UNREAD_COLOR = new Color(214, 118, 28);

    final Client client;
    final String roomId;

    private final JLabel titleLabel = new JLabel();
    private final JLabel membersLabel = new JLabel();
    private final JLabel gameStatusLabel = new JLabel(" ");
    private Timer gameTimer;
    private int gameRemainingSeconds;
    private EmojiDialog emojiDialog;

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
                if (emojiDialog != null) {
                    emojiDialog.dispose();
                }
                client.onChatRoomClosed(roomId);
            }
        });

        setLayout(new BorderLayout());

        // 상단: 방 제목, 참여자 목록, 기능 버튼
        JPanel topPanel = new JPanel(new BorderLayout(8, 4));
        topPanel.setBackground(HEADER_BG_COLOR);
        topPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setOpaque(false);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 14f));
        titleLabel.setForeground(new Color(34, 54, 24));
        membersLabel.setFont(membersLabel.getFont().deriveFont(11f));
        membersLabel.setForeground(new Color(80, 96, 72));
        infoPanel.add(titleLabel);
        infoPanel.add(membersLabel);
        gameStatusLabel.setFont(gameStatusLabel.getFont().deriveFont(Font.BOLD, 10f));
        gameStatusLabel.setForeground(ACCENT_TEXT_COLOR);
        infoPanel.add(gameStatusLabel);
        topPanel.add(infoPanel, BorderLayout.CENTER);

        JPanel topBtnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        topBtnPanel.setOpaque(false);
        inviteBtn.setFocusable(false);
        leaveBtn.setFocusable(false);
        gameBtn.setFocusable(false);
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
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        // 하단: 이모티콘·이미지 버튼 + 메시지 입력칸 + 전송 버튼
        JPanel bottomPanel = new JPanel(new BorderLayout(0, 4));
        bottomPanel.setBackground(Color.WHITE);
        bottomPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR),
                BorderFactory.createEmptyBorder(6, 8, 8, 8)));

        JPanel toolPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        toolPanel.setOpaque(false);
        emojiBtn.setFocusable(false);
        imageBtn.setFocusable(false);
        toolPanel.add(emojiBtn);
        toolPanel.add(imageBtn);
        bottomPanel.add(toolPanel, BorderLayout.NORTH);

        JPanel inputPanel = new JPanel(new BorderLayout(6, 0));
        inputPanel.setOpaque(false);
        sendBtn.setFocusable(false);
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendBtn, BorderLayout.EAST);
        bottomPanel.add(inputPanel, BorderLayout.CENTER);

        add(bottomPanel, BorderLayout.SOUTH);

        sendBtn.addActionListener(e -> sendTextMessage());
        inputField.addActionListener(e -> sendTextMessage());

        inviteBtn.addActionListener(e -> client.openInviteDialog(roomId));
        leaveBtn.addActionListener(e -> confirmLeaveRoom());
        gameBtn.addActionListener(e -> startMiniGame());
        emojiBtn.addActionListener(e -> openEmojiDialog());
        imageBtn.addActionListener(e -> chooseAndSendImage());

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

    // 게임 진행 중 채팅창을 다시 열었을 때 남은 시간 카운트다운을 이어서 표시
    public void resumeGameTimer(int remainingSeconds) {
        startCountdownTimer(remainingSeconds);
    }

    // 모든 참여자가 금칙어를 제출하면 비공개 규칙 안내 후 카운트다운 타이머 시작
    public void showGameStart(int seconds) {
        startCountdownTimer(seconds);

        JOptionPane.showMessageDialog(
                this,
                "금칙어 게임이 시작되었습니다!\n제한 시간: " + seconds + "초\n(금칙어는 게임 종료 시 공개됩니다)",
                "게임 시작",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void startCountdownTimer(int seconds) {
        gameBtn.setEnabled(false);
        gameRemainingSeconds = Math.max(0, seconds);
        gameStatusLabel.setText("게임 진행 중 · 남은 시간: " + gameRemainingSeconds + "초");

        if (gameTimer != null) {
            gameTimer.stop();
        }

        if (gameRemainingSeconds <= 0) {
            return;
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
    }

    // 금칙어가 채팅에 입력되면 팝업 대신 채팅창 안에 강조된 경고 안내 줄 출력
    public void showGameAlert(String message) {
        JPanel row = createGameAlertRow(message);
        appendRow(row);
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

    // [이모티콘] 버튼 클릭 시 이모티콘 선택 팝업 열기
    private void openEmojiDialog() {
        if (emojiDialog == null) {
            emojiDialog = new EmojiDialog(client, this, roomId);
        }
        emojiDialog.open(this);
    }

    // [이미지] 버튼 클릭 시 사진 파일을 골라 축소·Base64 인코딩 후 서버로 전송
    private void chooseAndSendImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("전송할 이미지 선택");
        chooser.setFileFilter(new FileNameExtensionFilter(
                "이미지 파일 (png, jpg, jpeg, gif)", "png", "jpg", "jpeg", "gif"));

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        try {
            String base64 = MediaUtil.encodeImageFile(file);
            client.send("/chat", roomId, "img", base64);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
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
            row = createChatRow(type, isMine, msgId, senderName, timestamp, unreadCount, data);
        }

        appendRow(row);
    }

    // 메시지 패널 맨 아래에 한 줄을 추가하고 스크롤을 끝으로 내림
    private void appendRow(JPanel row) {
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        messagePanel.add(row);
        messagePanel.revalidate();
        messagePanel.repaint();

        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = scrollPane.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    // 금칙어 사용 경고 전용 강조 배지 한 줄 만들기
    private JPanel createGameAlertRow(String text) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 6));
        row.setOpaque(false);

        JLabel label = new JLabel("[경고] " + text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 11f));
        label.setForeground(ALERT_TEXT_COLOR);
        label.setOpaque(true);
        label.setBackground(ALERT_BG_COLOR);
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ALERT_BORDER_COLOR),
                BorderFactory.createEmptyBorder(4, 12, 4, 12)));
        row.add(label);

        return row;
    }

    // /read_update 수신 시 해당 메시지의 안 읽은 사람 수 숫자를 갱신 (0이면 빈칸)
    public void updateUnread(int msgId, int unreadCount) {
        JLabel label = unreadLabels.get(msgId);
        if (label != null) {
            label.setText(unreadCount > 0 ? String.valueOf(unreadCount) : "");
        }
    }

    // 입장·퇴장 등 시스템 안내 문구 한 줄 만들기 (은은한 배지 배경 적용)
    private JPanel createSystemRow(String text) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 6));
        row.setOpaque(false);

        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(11f));
        label.setForeground(new Color(65, 80, 60));
        label.setOpaque(true);
        label.setBackground(SYS_BG_COLOR);
        label.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        row.add(label);

        return row;
    }

    // 일반 채팅 메시지 한 줄(발신자 이름 + 말풍선 + 바닥 정렬 안 읽은 수·시각) 만들기
    private JPanel createChatRow(String type, boolean isMine, int msgId, String senderName,
            String timestamp, int unreadCount, String data) {
        JPanel row = new JPanel(new FlowLayout(isMine ? FlowLayout.RIGHT : FlowLayout.LEFT, 6, 4));
        row.setOpaque(false);

        JComponent bubble = createMessageContent(type, isMine, data);
        bubble.setAlignmentY(Component.BOTTOM_ALIGNMENT);

        // 안 읽은 수와 전송 시각을 묶은 작은 라벨 영역 (말풍선 아래쪽 바닥선에 정렬)
        JPanel metaPanel = new JPanel();
        metaPanel.setLayout(new BoxLayout(metaPanel, BoxLayout.Y_AXIS));
        metaPanel.setOpaque(false);
        metaPanel.setAlignmentY(Component.BOTTOM_ALIGNMENT);

        float textAlign = isMine ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT;

        JLabel unreadLabel = new JLabel(unreadCount > 0 ? String.valueOf(unreadCount) : "");
        unreadLabel.setFont(unreadLabel.getFont().deriveFont(Font.BOLD, 10f));
        unreadLabel.setForeground(UNREAD_COLOR);
        unreadLabel.setAlignmentX(textAlign);
        unreadLabels.put(msgId, unreadLabel);

        JLabel timeLabel = new JLabel(timestamp);
        timeLabel.setFont(timeLabel.getFont().deriveFont(10f));
        timeLabel.setForeground(Color.GRAY);
        timeLabel.setAlignmentX(textAlign);

        metaPanel.add(unreadLabel);
        metaPanel.add(timeLabel);

        // 말풍선과 메타 정보를 가로 BoxLayout으로 묶어 바닥선(BOTTOM_ALIGNMENT) 맞춤
        JPanel alignedPair = new JPanel();
        alignedPair.setLayout(new BoxLayout(alignedPair, BoxLayout.X_AXIS));
        alignedPair.setOpaque(false);

        if (isMine) {
            // 내 메시지: 왼쪽 아래에 메타 정보, 오른쪽에 파파야 연두 말풍선
            alignedPair.add(metaPanel);
            alignedPair.add(Box.createHorizontalStrut(5));
            alignedPair.add(bubble);
            row.add(alignedPair);
        } else {
            // 상대 메시지: 위에 닉네임, 아래에 흰 말풍선 + 오른쪽 아래 메타 정보
            JPanel bodyPanel = new JPanel(new BorderLayout(0, 2));
            bodyPanel.setOpaque(false);

            JLabel nameLabel = new JLabel(senderName);
            nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD, 11f));
            nameLabel.setForeground(new Color(45, 62, 38));
            bodyPanel.add(nameLabel, BorderLayout.NORTH);

            alignedPair.add(bubble);
            alignedPair.add(Box.createHorizontalStrut(5));
            alignedPair.add(metaPanel);
            bodyPanel.add(alignedPair, BorderLayout.CENTER);

            row.add(bodyPanel);
        }

        return row;
    }

    // 메시지 유형(text / emoji / img)에 맞는 말풍선 컴포넌트 생성
    private JComponent createMessageContent(String type, boolean isMine, String data) {
        Color bubbleColor = isMine ? MY_BUBBLE_COLOR : OTHER_BUBBLE_COLOR;

        if ("emoji".equals(type)) {
            ImageIcon icon = MediaUtil.getEmojiIcon(data, 56);
            JLabel label = icon != null ? new JLabel(icon) : new JLabel("[이모티콘]");
            label.setOpaque(true);
            label.setBackground(bubbleColor);
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER_COLOR),
                    BorderFactory.createEmptyBorder(6, 8, 6, 8)));
            return label;
        }

        if ("img".equals(type)) {
            BufferedImage img = MediaUtil.decodeImage(data);
            JLabel label;
            if (img != null) {
                label = new JLabel(MediaUtil.scaleToFit(img, 220, 220));
                label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                label.setToolTipText("클릭하면 이미지를 크게 볼 수 있습니다.");
                label.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        showImagePreview(img);
                    }
                });
            } else {
                label = new JLabel("[이미지를 불러올 수 없습니다]");
            }
            label.setOpaque(true);
            label.setBackground(bubbleColor);
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER_COLOR),
                    BorderFactory.createEmptyBorder(4, 4, 4, 4)));
            return label;
        }

        // 텍스트 말풍선 (길면 자동 줄바꿈)
        JTextArea bubble = new JTextArea(data);
        bubble.setEditable(false);
        bubble.setOpaque(true);
        bubble.setBackground(bubbleColor);
        bubble.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR),
                BorderFactory.createEmptyBorder(6, 9, 6, 9)));
        if (data.length() > 16) {
            bubble.setLineWrap(true);
            bubble.setWrapStyleWord(true);
            bubble.setSize(new Dimension(200, Short.MAX_VALUE));
        }
        return bubble;
    }

    // 채팅창의 이미지를 클릭했을 때 원본(최대 760px) 크기로 띄워 주는 팝업
    private void showImagePreview(BufferedImage img) {
        JDialog dialog = new JDialog(this, "이미지 보기", false);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JLabel imgLabel = new JLabel(MediaUtil.scaleToFit(img, 760, 760));
        imgLabel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        dialog.add(imgLabel);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
}

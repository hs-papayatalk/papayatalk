package client;

import java.awt.Component;
import java.util.HashMap;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

// 서버에서 받은 금칙어 게임 프로토콜을 화면에 연결하는 클래스
class MiniGameController {
    private final Client client;
    // 금칙어 모집 중인 방의 제한 시간(초)
    private final HashMap<String, Integer> readyRoomSeconds = new HashMap<>();
    // 게임 진행 중인 방의 종료 예정 시각(ms) — 창을 닫았다 다시 열 때 남은 시간 복구에 사용
    private final HashMap<String, Long> gameEndTimes = new HashMap<>();
    // 게임 중 비공개로 보관했다가 종료 결과 팝업에서 공개할 금칙어 목록
    private final HashMap<String, String> hiddenWords = new HashMap<>();

    MiniGameController(Client client) {
        this.client = client;
    }

    boolean isActive(String roomId) {
        return readyRoomSeconds.containsKey(roomId) || gameEndTimes.containsKey(roomId);
    }

    // 로그아웃 시 기존 계정의 게임 상태 초기화
    void reset() {
        readyRoomSeconds.clear();
        gameEndTimes.clear();
        hiddenWords.clear();
    }

    // 채팅창을 새로 열었을 때 현재 진행 중인 게임 상태와 남은 시간 타이머를 화면에 동기화
    void syncRoomFrame(String roomId, ChatRoomFrame frame) {
        Long endTime = gameEndTimes.get(roomId);
        if (endTime != null) {
            int remaining = (int) Math.max(0, Math.ceil((endTime - System.currentTimeMillis()) / 1000.0));
            frame.resumeGameTimer(remaining);
            return;
        }

        Integer readySec = readyRoomSeconds.get(roomId);
        if (readySec != null) {
            frame.showGameReady(readySec);
        }
    }

    // /game_event 수신 처리
    void handleGameEvent(String[] args) {
        // Swing 화면 변경은 항상 이벤트 디스패치 스레드에서 실행
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> handleGameEvent(args));
            return;
        }

        if (args.length != 4) {
            return;
        }

        String roomId = args[1];
        String eventType = args[2];
        String data = args[3];

        ChatRoomFrame frame = client.openRooms.get(roomId);
        Component parent = frame != null ? frame : client.mainFrame;

        switch (eventType) {
            case "ready":
                int readySeconds;
                try {
                    readySeconds = Integer.parseInt(data);
                } catch (NumberFormatException e) {
                    return;
                }

                readyRoomSeconds.put(roomId, readySeconds);

                // 채팅창이 닫혀 있으면 자동으로 먼저 연 뒤 금칙어 입력창 표시
                if (frame == null) {
                    client.openChatRoom(roomId);
                    frame = client.openRooms.get(roomId);
                }
                if (frame != null) {
                    frame.showGameReady(readySeconds);
                }

                final int secForPrompt = readySeconds;
                SwingUtilities.invokeLater(() -> promptGameWord(roomId, secForPrompt));
                break;

            case "start":
                // START 데이터 형식: 제한시간,금칙어1,금칙어2,...
                String[] startData = data.split(",", -1);
                if (startData.length < 2) {
                    return;
                }

                int seconds;
                try {
                    seconds = Integer.parseInt(startData[0]);
                } catch (NumberFormatException e) {
                    return;
                }

                StringBuilder words = new StringBuilder();
                for (int i = 1; i < startData.length; i++) {
                    if (words.length() > 0) {
                        words.append(", ");
                    }
                    words.append(startData[i]);
                }

                readyRoomSeconds.remove(roomId);
                gameEndTimes.put(roomId, System.currentTimeMillis() + seconds * 1000L);
                hiddenWords.put(roomId, words.toString());

                if (frame != null) {
                    frame.showGameStart(seconds);
                } else {
                    JOptionPane.showMessageDialog(
                            parent,
                            "금칙어 게임이 시작되었습니다!\n제한 시간: " + seconds + "초\n(금칙어는 게임 종료 시 공개됩니다)",
                            "게임 시작",
                            JOptionPane.INFORMATION_MESSAGE);
                }
                break;

            case "alert":
                // 경고는 팝업 대신 채팅창 안의 강조 시스템 안내 줄로 출력
                if (frame != null) {
                    frame.showGameAlert(data);
                }
                break;

            default:
                System.out.println("알 수 없는 게임 이벤트: " + eventType);
        }
    }

    // READY 이벤트를 받으면 참여자에게 금칙어 입력창 표시
    private void promptGameWord(String roomId, int seconds) {
        ChatRoomFrame frame = client.openRooms.get(roomId);
        Component parent = frame != null ? frame : client.mainFrame;
        RoomItem room = client.rooms.get(roomId);
        String roomPrefix = room != null ? "[" + room.title + "] " : "";

        while (client.connected && readyRoomSeconds.containsKey(roomId)) {
            String word = JOptionPane.showInputDialog(
                    parent,
                    roomPrefix + "금칙어 게임에서 사용할 금칙어를 하나 입력하세요.\n"
                            + "모든 참여자가 제출하면 게임이 시작됩니다.\n"
                            + "제한 시간: " + seconds + "초",
                    "금칙어 제출",
                    JOptionPane.QUESTION_MESSAGE);

            // 게임을 시작하려면 모든 참여자가 금칙어를 제출해야 함
            if (word == null) {
                JOptionPane.showMessageDialog(
                        parent, "금칙어를 제출해야 게임이 시작됩니다.");
                continue;
            }

            word = word.trim();
            if (word.isEmpty()) {
                JOptionPane.showMessageDialog(parent, "금칙어를 입력해 주세요.");
                continue;
            }

            // 콤마, 콜론, 공백은 서버와 데이터 구분에 사용하므로 입력 제한
            if (word.contains(",") || word.contains(":") || word.matches(".*\\s+.*")) {
                JOptionPane.showMessageDialog(
                        parent, "금칙어는 공백, 쉼표, 콜론 없이 한 단어로 입력해 주세요.");
                continue;
            }

            client.send("/game_word", roomId, word);
            return;
        }
    }

    // /game_result 수신 시 결과 팝업 표시
    void handleGameResult(String[] args) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> handleGameResult(args));
            return;
        }

        // 26번 프로토콜: /game_result\t방번호\t닉네임1\t벌점1[\t닉네임2\t벌점2...]
        if (args.length < 4 || (args.length - 2) % 2 != 0) {
            return;
        }

        String roomId = args[1];
        readyRoomSeconds.remove(roomId);
        gameEndTimes.remove(roomId);
        String revealedWords = hiddenWords.remove(roomId);

        StringBuilder resultText = new StringBuilder("금칙어 게임이 종료되었습니다!\n\n");

        int rank = 1;
        int previousScore = -1;
        int validCount = 0;

        for (int i = 2; i < args.length; i += 2) {
            String playerName = args[i];
            int score;
            try {
                score = Integer.parseInt(args[i + 1]);
            } catch (NumberFormatException e) {
                continue;
            }

            if (validCount > 0 && score != previousScore) {
                rank = validCount + 1;
            }

            resultText.append(rank).append("위  ")
                    .append(playerName).append(" - ")
                    .append(score).append("점\n");

            previousScore = score;
            validCount++;
        }

        if (validCount == 0) {
            resultText.append("결과가 없습니다.");
        }

        if (revealedWords != null && !revealedWords.isEmpty()) {
            resultText.append("\n공개된 금칙어: ").append(revealedWords);
        }

        ChatRoomFrame frame = client.openRooms.get(roomId);
        if (frame != null) {
            frame.showGameResult(resultText.toString());
        } else {
            JOptionPane.showMessageDialog(
                    client.mainFrame, resultText.toString(), "금칙어 게임 결과",
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }
}

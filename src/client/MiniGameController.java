package client;

import java.awt.Component;
import java.util.HashSet;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

// 서버에서 받은 금칙어 게임 프로토콜을 화면에 연결하는 클래스
class MiniGameController {
    private final Client client;
    private final HashSet<String> activeRoomIds = new HashSet<>();

    MiniGameController(Client client) {
        this.client = client;
    }

    boolean isActive(String roomId) {
        return activeRoomIds.contains(roomId);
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
                activeRoomIds.add(roomId);

                int readySeconds;
                try {
                    readySeconds = Integer.parseInt(data);
                } catch (NumberFormatException e) {
                    return;
                }

                if (frame != null) {
                    frame.showGameReady(readySeconds);
                }

                promptGameWord(roomId, readySeconds);
                break;

            case "start":
                activeRoomIds.add(roomId);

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

                if (frame != null) {
                    frame.showGameStart(seconds, words.toString());
                } else {
                    JOptionPane.showMessageDialog(
                            parent,
                            "금칙어 게임이 시작되었습니다!\n금칙어: " + words
                                    + "\n제한 시간: " + seconds + "초",
                            "게임 시작",
                            JOptionPane.INFORMATION_MESSAGE);
                }
                break;

            case "alert":
                // ALERT 데이터는 서버가 만든 안내 문장 그대로 표시
                if (frame != null) {
                    frame.showGameAlert(data);
                } else {
                    JOptionPane.showMessageDialog(
                            parent, data, "금칙어 경고", JOptionPane.WARNING_MESSAGE);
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

        while (client.connected) {
            String word = JOptionPane.showInputDialog(
                    parent,
                    "게임에서 사용할 금칙어를 하나 입력하세요.\n"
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
        activeRoomIds.remove(roomId);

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

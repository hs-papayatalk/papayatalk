package server;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Comparator;
import java.util.Locale;
import java.util.Timer;
import java.util.TimerTask;

// 금칙어 게임의 시작, 진행, 판정, 결과 처리를 담당하는 클래스
public class MiniGameService {
    private final Server server;
    private final HashMap<String, MiniGame> games = new HashMap<>();

    MiniGameService(Server server) {
        this.server = server;
    }

    // 방 번호로 게임이 진행 중인지 확인
    boolean isActive(String roomId) {
        return games.containsKey(roomId);
    }

    private MiniGame getGame(String roomId) {
        return games.get(roomId);
    }

    // /game_start\t방번호\t제한시간(초)
    void handleGameStart(UserThread sender, String[] args) {
        if (args.length != 3) {
            sender.send("/error", "/game_start", "메시지 형식이 올바르지 않습니다.");
            return;
        }

        String roomId = args[1];
        ChatRoom room = server.roomService.getRoom(roomId);

        if (room == null || !room.hasMember(sender.user)) {
            sender.send("/error", "/game_start", "참여 중인 채팅방이 아닙니다.");
            return;
        }

        if (games.containsKey(roomId)) {
            sender.send("/error", "/game_start", "이미 게임이 진행 중입니다.");
            return;
        }

        int seconds;
        try {
            seconds = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            sender.send("/error", "/game_start", "제한 시간은 숫자로 입력해 주세요.");
            return;
        }

        if (seconds < 5 || seconds > 600) {
            sender.send("/error", "/game_start", "제한 시간은 5초부터 600초까지 입력할 수 있습니다.");
            return;
        }

        if (room.members.size() < 2) {
            sender.send("/error", "/game_start", "게임을 시작하려면 참여자가 2명 이상이어야 합니다.");
            return;
        }

        // 게임 참여자가 모두 접속 중인지 확인
        for (User member : room.members) {
            if (!server.onlineUsers.containsKey(member.id)) {
                sender.send("/error", "/game_start",
                        member.name + "님이 접속 중이 아니어서 게임을 시작할 수 없습니다.");
                return;
            }
        }

        MiniGame game = new MiniGame(room, seconds);
        games.put(roomId, game);

        // 모든 참여자에게 금칙어 입력을 요청
        broadcast(game, "/game_event", roomId, "ready", seconds);
        System.out.printf("금칙어 게임 준비 (방번호: %s, 제한시간: %d초)%n", roomId, seconds);
    }

    // /game_word\t방번호\t금칙어
    void handleGameWord(UserThread sender, String[] args) {
        if (args.length != 3) {
            sender.send("/error", "/game_word", "메시지 형식이 올바르지 않습니다.");
            return;
        }

        String roomId = args[1];
        ChatRoom room = server.roomService.getRoom(roomId);
        MiniGame game = getGame(roomId);

        if (room == null || !room.hasMember(sender.user)) {
            sender.send("/error", "/game_word", "참여 중인 채팅방이 아닙니다.");
            return;
        }

        if (game == null || game.started) {
            sender.send("/error", "/game_word", "금칙어를 제출할 수 있는 게임이 없습니다.");
            return;
        }

        if (!game.players.containsKey(sender.user.id)) {
            sender.send("/error", "/game_word", "현재 게임 참여자가 아닙니다.");
            return;
        }

        if (game.tabooWords.containsKey(sender.user.id)) {
            sender.send("/error", "/game_word", "이미 금칙어를 제출했습니다.");
            return;
        }

        String word = args[2].trim();
        if (word.isEmpty()
                || word.contains(",")
                || word.contains(":")
                || word.matches(".*\\s+.*")) {
            sender.send("/error", "/game_word",
                    "금칙어는 공백, 쉼표, 콜론 없이 한 단어로 입력해 주세요.");
            return;
        }

        game.tabooWords.put(sender.user.id, word);
        System.out.printf("금칙어 제출 (방번호: %s, 사용자: %s)%n", roomId, sender.user.id);

        // 현재 남아 있는 게임 참여자가 모두 제출하면 게임 시작
        if (game.tabooWords.size() == game.players.size()) {
            startGame(room, game);
        }
    }

    // 모든 금칙어가 제출되면 서버 타이머를 시작
    private void startGame(ChatRoom room, MiniGame game) {
        if (game.started || games.get(room.roomId) != game) {
            return;
        }

        game.started = true;

        // START 데이터: 제한시간,금칙어1,금칙어2,...
        StringBuilder data = new StringBuilder();
        data.append(game.durationSeconds);
        for (String word : game.tabooWords.values()) {
            data.append(",").append(word);
        }

        broadcast(game, "/game_event", room.roomId, "start", data.toString());

        game.timer = new Timer(true);
        game.timer.schedule(new TimerTask() {
            @Override
            public void run() {
                synchronized (server) {
                    finishGame(room, game);
                }
            }
        }, game.durationSeconds * 1000L);

        System.out.printf("금칙어 게임 시작 (방번호: %s, 제한시간: %d초)%n",
                room.roomId, game.durationSeconds);
    }

    // 채팅 메시지에 금칙어가 포함되면 벌점을 1점 추가
    void checkMessage(ChatRoom room, UserThread sender, String message) {
        MiniGame game = getGame(room.roomId);
        if (game == null || !game.started || !game.penalties.containsKey(sender.user.id)) {
            return;
        }

        String lowerMessage = message.toLowerCase(Locale.ROOT);

        for (String word : game.tabooWords.values()) {
            if (lowerMessage.contains(word.toLowerCase(Locale.ROOT))) {
                int score = game.penalties.get(sender.user.id) + 1;
                game.penalties.put(sender.user.id, score);

                // ALERT 데이터는 탭으로 나누지 않는 일반 안내 문장으로 전송
                String data = sender.user.name + "님이 금칙어 '" + word
                        + "'를 사용했습니다. 누적 벌점: " + score + "점";
                broadcast(game, "/game_event", room.roomId, "alert", data);
                break; // 한 메시지에서 여러 금칙어가 있어도 벌점은 1점만 추가
            }
        }
    }

    // 방에서 나가거나 접속이 끊긴 사용자를 현재 게임 참여자에서 제외
    void handlePlayerLeave(ChatRoom room, User user) {
        MiniGame game = getGame(room.roomId);
        if (game == null || !game.players.containsKey(user.id)) {
            return;
        }

        game.players.remove(user.id);
        game.tabooWords.remove(user.id);
        game.penalties.remove(user.id);

        if (game.players.isEmpty()) {
            if (game.timer != null) {
                game.timer.cancel();
            }
            games.remove(room.roomId);
            return;
        }

        // 참여자가 줄어들어 남은 사람 모두 제출한 상태라면 바로 시작
        if (!game.started && game.tabooWords.size() == game.players.size()) {
            startGame(room, game);
        }
    }

    // 접속이 끊긴 사용자를 모든 진행 중인 게임에서 제외
    void handleUserDisconnect(User user) {
        ArrayList<ChatRoom> rooms = new ArrayList<>(server.roomService.rooms.values());
        for (ChatRoom room : rooms) {
            handlePlayerLeave(room, user);
        }
    }

    // 제한 시간이 끝나면 벌점이 낮은 순서로 결과 전송
    private void finishGame(ChatRoom room, MiniGame game) {
        if (games.get(room.roomId) != game) {
            return;
        }

        if (game.timer != null) {
            game.timer.cancel();
        }

        ArrayList<User> ranking = new ArrayList<>(game.players.values());
        Collections.sort(ranking, new Comparator<User>() {
            @Override
            public int compare(User first, User second) {
                return Integer.compare(
                        game.penalties.get(first.id), game.penalties.get(second.id));
            }
        });

        // 26번 프로토콜: /game_result\t방번호\t닉네임1\t벌점1[\t닉네임2\t벌점2...]
        // 닉네임과 벌점을 각각 별도 탭 필드로 전송
        ArrayList<Object> result = new ArrayList<>();
        result.add("/game_result");
        result.add(room.roomId);

        for (User member : ranking) {
            result.add(member.name);
            result.add(game.penalties.get(member.id));
        }

        games.remove(room.roomId);
        broadcast(game, result.toArray());
        System.out.printf("금칙어 게임 종료 (방번호: %s)%n", room.roomId);
    }

    private void broadcast(MiniGame game, Object... args) {
        for (User member : game.players.values()) {
            server.sendTo(member, args);
        }
    }
}

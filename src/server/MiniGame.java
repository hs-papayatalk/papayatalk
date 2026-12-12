package server;

import java.util.LinkedHashMap;
import java.util.Timer;

// 한 채팅방에서 진행 중인 금칙어 게임의 정보만 저장하는 클래스
class MiniGame {
    final int durationSeconds;

    // 게임 시작 시 참여자와 벌점을 저장
    final LinkedHashMap<String, User> players = new LinkedHashMap<>();
    final LinkedHashMap<String, String> tabooWords = new LinkedHashMap<>();
    final LinkedHashMap<String, Integer> penalties = new LinkedHashMap<>();

    boolean started;
    Timer timer;

    MiniGame(ChatRoom room, int durationSeconds) {
        this.durationSeconds = durationSeconds;

        for (User member : room.members) {
            players.put(member.id, member);
            penalties.put(member.id, 0);
        }
    }
}

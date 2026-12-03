package server;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ChatMessage {
    int id;
    String type; // text, sys (추후 emoji, img 확장)
    String senderName;
    String time;
    String content;
    // 아직 메시지를 읽지 않은 참여자 집합
    Set<User> unreadUsers = ConcurrentHashMap.newKeySet();

    ChatMessage(int id, String type, String senderName, String time, String content) {
        this.id = id;
        this.type = type;
        this.senderName = senderName;
        this.time = time;
        this.content = content;
    }
}

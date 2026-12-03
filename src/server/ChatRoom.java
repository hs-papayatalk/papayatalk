package server;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class ChatRoom {
    String id;
    String title;
    Set<User> members = ConcurrentHashMap.newKeySet();
    List<ChatMessage> messages = new ArrayList<>();
    AtomicInteger nextMsgId = new AtomicInteger(1);

    ChatRoom(String id, String title) {
        this.id = id;
        this.title = title;
    }

    // 메시지 번호 발급과 저장이 겹치지 않도록 동기화
    synchronized ChatMessage addMessage(String type, User sender, String time, String content) {
        ChatMessage msg = new ChatMessage(
                nextMsgId.getAndIncrement(),
                type,
                sender != null ? sender.name : "SYSTEM",
                time,
                content);
        if (!type.equals("sys")) {
            for (User member : members) {
                if (member != sender) {
                    msg.unreadUsers.add(member);
                }
            }
        }
        messages.add(msg);
        return msg;
    }

    synchronized List<ChatMessage> copyMessages() {
        return new ArrayList<>(messages);
    }
}

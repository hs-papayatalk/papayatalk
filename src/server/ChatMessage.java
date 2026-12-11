package server;

import java.util.Collection;
import java.util.HashSet;

// 채팅방에 오가는 메시지 하나의 정보를 담아두는 클래스
public class ChatMessage {
    final int msgId;
    final String type; // "text", "emoji", "img", "sys"
    final String senderId;
    final String senderName;
    final String timestamp; // "HH:mm"
    final String data;
    // 이 메시지를 읽은 사용자 아이디 목록 (나중에 /read 기능에서 사용)
    final HashSet<String> readUserIds = new HashSet<>();

    ChatMessage(int msgId, String type, String senderId, String senderName, String timestamp, String data) {
        this.msgId = msgId;
        this.type = type;
        this.senderId = senderId;
        this.senderName = senderName;
        this.timestamp = timestamp;
        this.data = data;

        // 일반 메시지는 보낸 사람 본인을 이미 읽은 것으로 처리
        if (!"sys".equals(type) && senderId != null && !senderId.isEmpty()) {
            readUserIds.add(senderId);
        }
    }

    // 현재 방 참여자 중 아직 이 메시지를 읽지 않은 사람 수를 계산해 반환
    int getUnreadCount(Collection<User> members) {
        if ("sys".equals(type)) {
            return 0;
        }

        int unread = 0;
        for (User member : members) {
            if (!readUserIds.contains(member.id)) {
                unread++;
            }
        }
        return unread;
    }

    // /chat_recv로 보낼 발신자 문자열 반환 ("아이디:닉네임" 또는 시스템 알림은 "system")
    String toSenderField() {
        if ("sys".equals(type)) {
            return "system";
        }
        return senderId + ":" + senderName;
    }
}

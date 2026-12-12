package server;

import java.util.ArrayList;
import java.util.LinkedHashSet;

// 채팅방 하나의 정보(방번호, 제목, 참여자 목록)를 담아두는 클래스
public class ChatRoom {
    final String roomId;
    String title;
    // 들어온 순서를 유지하고 같은 사람이 중복으로 들어가지 않게 LinkedHashSet 사용
    final LinkedHashSet<User> members = new LinkedHashSet<>();
    // 방에 쌓인 메시지 목록과 다음에 붙일 메시지 번호
    final ArrayList<ChatMessage> messages = new ArrayList<>();
    int nextMsgId = 1;
    // 현재 방에서 진행 중인 금칙어 게임 (없으면 null)
    MiniGame miniGame;

    ChatRoom(String roomId, String title) {
        this.roomId = roomId;
        this.title = title;
    }

    // 해당 사용자가 이 채팅방에 속해 있는지 확인
    boolean hasMember(User user) {
        return members.contains(user);
    }

    // 새 메시지를 번호를 붙여 방 목록에 저장하고 반환
    ChatMessage addMessage(String type, String senderId, String senderName, String timestamp, String data) {
        ChatMessage msg = new ChatMessage(nextMsgId++, type, senderId, senderName, timestamp, data);
        messages.add(msg);
        return msg;
    }

    // /room_info로 보낼 참여자 목록을 "아이디:닉네임,아이디:닉네임" 문자열로 만들어 반환
    String toMemberListString() {
        StringBuilder sb = new StringBuilder();

        for (User member : members) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(member.id).append(':').append(member.name);
        }

        return sb.toString();
    }
}

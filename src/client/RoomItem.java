package client;

import java.util.ArrayList;

// 서버에서 받은 채팅방 하나의 정보를 클라이언트 쪽에 보관하는 클래스
public class RoomItem {
    final String roomId;
    String title;
    final ArrayList<String> memberIds = new ArrayList<>();
    final ArrayList<String> memberNames = new ArrayList<>();
    String lastMessage = "";
    // 채팅창이 닫혀 있는 동안 새로 도착한 안 읽은 메시지 수
    int unreadCount = 0;

    RoomItem(String roomId, String title, String memberListStr) {
        this.roomId = roomId;
        update(title, memberListStr);
    }

    // 서버에서 받은 방 제목과 참여자 문자열("아이디:닉네임,아이디:닉네임")을 나눠서 목록에 반영
    void update(String title, String memberListStr) {
        this.title = title;
        memberIds.clear();
        memberNames.clear();

        if (memberListStr == null || memberListStr.isEmpty()) {
            return;
        }

        String[] entries = memberListStr.split(",");
        for (String entry : entries) {
            int sep = entry.indexOf(':');
            if (sep <= 0) {
                continue;
            }
            memberIds.add(entry.substring(0, sep));
            memberNames.add(entry.substring(sep + 1));
        }
    }

    // 메인 화면 채팅방 목록에 보여줄 한 줄 문자열
    String toListText() {
        String base = title + " (" + memberIds.size() + "명)";
        if (lastMessage == null || lastMessage.isEmpty()) {
            return base;
        }
        String preview = lastMessage.length() > 16
                ? lastMessage.substring(0, 16) + "..."
                : lastMessage;
        return base + " - " + preview;
    }

    // 참여자 닉네임을 쉼표로 이어서 반환
    String getMemberSummary() {
        return String.join(", ", memberNames);
    }
}

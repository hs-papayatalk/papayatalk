package server;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;

// 채팅방 만들기(/create_room), 방 정보 전달(/room_info), 로그인 시 방 목록 복원을 처리하는 클래스
// UserThread.run()의 synchronized(server) 안에서 호출되므로 여러 스레드가 동시에 건드려도 안전함
public class RoomService {
    final Server server;
    // 만들어진 순서대로 채팅방을 담아두고 방번호로 바로 찾기 위한 맵
    final LinkedHashMap<String, ChatRoom> rooms = new LinkedHashMap<>();
    int nextRoomId = 1;

    RoomService(Server server) {
        this.server = server;
    }

    // 13번 프로토콜: /create_room\t방제목\t초대아이디1[\t초대아이디2...]
    void handleCreateRoom(UserThread sender, String[] args) {
        if (args.length < 3) {
            sender.send("/error", "/create_room", "메시지 형식이 올바르지 않습니다.");
            return;
        }

        User creator = sender.user;
        LinkedHashSet<User> invited = new LinkedHashSet<>();

        // 초대할 사람들이 실제로 가입된 친구인지 확인 (본인과 중복 아이디는 건너뜀)
        for (int i = 2; i < args.length; i++) {
            String targetId = args[i].trim();

            if (targetId.isEmpty()) {
                sender.send("/error", "/create_room", "초대할 아이디가 올바르지 않습니다.");
                return;
            }

            User target = server.users.get(targetId);

            if (target == null) {
                sender.send("/error", "/create_room", "존재하지 않는 아이디입니다: " + targetId);
                return;
            }

            if (target == creator) {
                continue;
            }

            if (!creator.friends.contains(target)) {
                sender.send("/error", "/create_room", "친구 목록에 있는 사용자만 초대할 수 있습니다: " + targetId);
                return;
            }

            invited.add(target);
        }

        if (invited.isEmpty()) {
            sender.send("/error", "/create_room", "초대할 친구를 1명 이상 선택해 주세요.");
            return;
        }

        // 방 제목을 안 적고 만들면 참여자 닉네임을 이어 붙여 자동으로 제목을 정함
        String title = args[1].trim();
        if (title.isEmpty()) {
            title = buildAutoTitle(creator, invited);
        }

        String roomId = String.valueOf(nextRoomId++);
        ChatRoom room = new ChatRoom(roomId, title);
        room.members.add(creator);
        room.members.addAll(invited);
        rooms.put(roomId, room);

        // 접속 중인 참여자 모두에게 새 방 정보를 보내고, 방 만든 사람에게 성공 응답 전송
        sendRoomInfo(room);
        sender.send("/ok", "/create_room", roomId);

        System.out.printf("채팅방 생성 (방번호: %s, 제목: %s, 인원: %d)%n",
                roomId, title, room.members.size());
    }

    // 14번 프로토콜: /room_info\t방번호\t방제목\t참여자목록 을 방 참여자 모두에게 전송
    void sendRoomInfo(ChatRoom room) {
        broadcast(room, "/room_info", room.roomId, room.title, room.toMemberListString());
    }

    // 로그인할 때 이 사용자가 들어가 있는 채팅방 목록을 다시 보내줌
    void sendUserRooms(User user) {
        for (ChatRoom room : rooms.values()) {
            if (room.hasMember(user)) {
                server.sendTo(user, "/room_info", room.roomId, room.title, room.toMemberListString());
            }
        }
    }

    // 방번호로 채팅방 찾기 (나중에 채팅·초대·나가기 기능에서도 사용)
    ChatRoom getRoom(String roomId) {
        return rooms.get(roomId);
    }

    // 이 방에서 현재 접속 중인 참여자 모두에게 메시지 전송
    void broadcast(ChatRoom room, Object... args) {
        for (User member : room.members) {
            server.sendTo(member, args);
        }
    }

    // 방 제목이 비어 있을 때 참여자 닉네임을 쉼표로 이어 기본 제목 만들기
    private String buildAutoTitle(User creator, LinkedHashSet<User> invited) {
        StringBuilder sb = new StringBuilder(creator.name);
        for (User target : invited) {
            sb.append(", ").append(target.name);
        }
        return sb.toString();
    }
}

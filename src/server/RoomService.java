package server;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class RoomService {
    Server server;
    ConcurrentHashMap<String, ChatRoom> rooms = new ConcurrentHashMap<>();
    AtomicInteger nextRoomId = new AtomicInteger(1);
    DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm");

    RoomService(Server server) {
        this.server = server;
    }

    // 로그인 시 기존에 참여 중이던 채팅방 목록 복원
    void onLogin(User user) {
        List<ChatRoom> myRooms = new ArrayList<>(user.rooms);
        myRooms.sort(Comparator.comparingInt(r -> Integer.parseInt(r.id)));
        for (ChatRoom room : myRooms) {
            sendRoomInfo(room, user);
        }
    }

    void sendRoomInfo(ChatRoom room, User target) {
        server.sendTo(target, "/room_info", room.id, room.title, buildMemberNames(room));
    }

    void broadcastRoomInfo(ChatRoom room) {
        String memberNames = buildMemberNames(room);
        for (User member : room.members) {
            server.sendTo(member, "/room_info", room.id, room.title, memberNames);
        }
    }

    String buildMemberNames(ChatRoom room) {
        List<String> names = new ArrayList<>();
        for (User member : room.members) {
            names.add(member.name);
        }
        Collections.sort(names);
        return String.join(", ", names);
    }

    // /create_room\t방제목\t초대id1\t초대id2...
    void handleCreateRoom(UserThread ut, String[] args) {
        if (ut.user == null) {
            return;
        }
        String title = args.length > 1 ? args[1].trim() : "";

        ArrayList<User> invited = new ArrayList<>();
        invited.add(ut.user);
        for (int i = 2; i < args.length; i++) {
            String targetId = args[i].trim();
            if (targetId.isEmpty()) {
                continue;
            }
            User target = server.users.get(targetId);
            if (target == null) {
                ut.send("/error", "/create_room", "존재하지 않는 아이디: " + targetId);
                return;
            }
            if (!invited.contains(target)) {
                invited.add(target);
            }
        }
        if (invited.size() < 2) {
            ut.send("/error", "/create_room", "대화할 상대를 1명 이상 선택해 주세요");
            return;
        }

        if (title.isEmpty()) {
            List<String> names = new ArrayList<>();
            for (User u : invited) {
                names.add(u.name);
            }
            title = String.join(", ", names);
        }

        String roomId = String.valueOf(nextRoomId.getAndIncrement());
        ChatRoom room = new ChatRoom(roomId, title);
        for (User u : invited) {
            room.members.add(u);
            u.rooms.add(room);
        }
        rooms.put(roomId, room);

        broadcastRoomInfo(room);
        ut.send("/ok", "/create_room", roomId);
    }

    // /invite\t방번호\t초대아이디
    void handleInvite(UserThread ut, String[] args) {
        if (ut.user == null || args.length < 3) {
            return;
        }
        ChatRoom room = rooms.get(args[1]);
        if (room == null || !room.members.contains(ut.user)) {
            ut.send("/error", "/invite", "참여 중인 채팅방이 아닙니다");
            return;
        }
        User target = server.users.get(args[2].trim());
        if (target == null) {
            ut.send("/error", "/invite", "존재하지 않는 아이디입니다");
            return;
        }
        if (!room.members.add(target)) {
            ut.send("/error", "/invite", "이미 채팅방에 참여 중인 사용자입니다");
            return;
        }
        target.rooms.add(room);

        broadcastRoomInfo(room);
        broadcastSystemMessage(room, target.name + "님이 초대되었습니다.");
        ut.send("/ok", "/invite", room.id, target.id);
    }

    // /leave\t방번호
    void handleLeave(UserThread ut, String[] args) {
        if (ut.user == null || args.length < 2) {
            return;
        }
        ChatRoom room = rooms.get(args[1]);
        if (room == null || !room.members.remove(ut.user)) {
            ut.send("/error", "/leave", "참여 중인 채팅방이 아닙니다");
            return;
        }
        ut.user.rooms.remove(room);

        // 퇴장한 사용자의 미확인 카운트 정리
        for (ChatMessage msg : room.copyMessages()) {
            if (msg.unreadUsers.remove(ut.user)) {
                broadcastReadUpdate(room, msg);
            }
        }

        ut.send("/ok", "/leave", room.id);

        if (room.members.isEmpty()) {
            rooms.remove(room.id);
            return;
        }
        broadcastRoomInfo(room);
        broadcastSystemMessage(room, ut.user.name + "님이 나갔습니다.");
    }

    // /chat\t방번호\t유형\t데이터
    void handleChat(UserThread ut, String[] args) {
        if (ut.user == null || args.length < 4) {
            return;
        }
        ChatRoom room = rooms.get(args[1]);
        if (room == null || !room.members.contains(ut.user)) {
            ut.send("/error", "/chat", "참여 중인 채팅방이 아닙니다");
            return;
        }
        String type = args[2];
        String content = args[3].replace("\r", "").replace("\n", " ");
        if (content.trim().isEmpty()) {
            return;
        }

        String time = LocalTime.now().format(timeFmt);
        ChatMessage msg = room.addMessage(type, ut.user, time, content);
        broadcastMessage(room, msg);
    }

    // /history_req\t방번호
    void handleHistoryReq(UserThread ut, String[] args) {
        if (ut.user == null || args.length < 2) {
            return;
        }
        ChatRoom room = rooms.get(args[1]);
        if (room == null || !room.members.contains(ut.user)) {
            return;
        }
        List<ChatMessage> list = room.copyMessages();
        int total = list.size();
        for (int i = 0; i < total; i++) {
            ChatMessage msg = list.get(i);
            ut.send("/history_res",
                    room.id,
                    (i + 1) + "/" + total,
                    msg.type,
                    msg.id,
                    msg.senderName,
                    msg.time,
                    msg.unreadUsers.size(),
                    msg.content);
        }
    }

    // /read\t방번호\t마지막읽은메시지ID
    void handleRead(UserThread ut, String[] args) {
        if (ut.user == null || args.length < 3) {
            return;
        }
        ChatRoom room = rooms.get(args[1]);
        if (room == null || !room.members.contains(ut.user)) {
            return;
        }
        int lastMsgId;
        try {
            lastMsgId = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            return;
        }

        for (ChatMessage msg : room.copyMessages()) {
            if (msg.id <= lastMsgId && msg.unreadUsers.remove(ut.user)) {
                broadcastReadUpdate(room, msg);
            }
        }
    }

    void broadcastSystemMessage(ChatRoom room, String text) {
        String time = LocalTime.now().format(timeFmt);
        ChatMessage msg = room.addMessage("sys", null, time, text);
        broadcastMessage(room, msg);
    }

    void broadcastMessage(ChatRoom room, ChatMessage msg) {
        for (User member : room.members) {
            server.sendTo(member,
                    "/chat_recv",
                    room.id,
                    msg.type,
                    msg.id,
                    msg.senderName,
                    msg.time,
                    msg.unreadUsers.size(),
                    msg.content);
        }
    }

    void broadcastReadUpdate(ChatRoom room, ChatMessage msg) {
        int unread = msg.unreadUsers.size();
        for (User member : room.members) {
            server.sendTo(member, "/read_update", room.id, msg.id, unread);
        }
    }
}

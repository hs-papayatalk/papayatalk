package server;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

// 채팅방 정보와 채팅 내역을 data/papaya-rooms.txt에 저장하고 불러오는 클래스
// ROOM\t방번호\t제목\t참여자아이디들
// MSG\t방번호\t메시지ID\t유형\t발신자아이디\t발신자닉네임\t시각\t데이터\t읽은사람아이디들
// 문자열 값은 쉼표·콜론이 섞여도 되도록 Base64로, 목록은 Base64 값을 쉼표로 이어 저장
public class RoomStore {
    private final Path filePath;

    RoomStore(Path filePath) {
        this.filePath = filePath.toAbsolutePath().normalize();
    }

    Path getFilePath() {
        return filePath;
    }

    void save(Collection<ChatRoom> rooms) throws IOException {
        Files.createDirectories(filePath.getParent());

        try (BufferedWriter out = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
            for (ChatRoom room : rooms) {
                ArrayList<String> memberIds = new ArrayList<>();
                for (User member : room.members) {
                    memberIds.add(member.id);
                }

                out.write(String.join("\t", "ROOM", room.roomId, encode(room.title), encodeList(memberIds)));
                out.newLine();

                for (ChatMessage msg : room.messages) {
                    out.write(String.join("\t",
                            "MSG",
                            room.roomId,
                            String.valueOf(msg.msgId),
                            msg.type,
                            encode(msg.senderId),
                            encode(msg.senderName),
                            msg.timestamp,
                            encode(msg.data),
                            encodeList(msg.readUserIds)));
                    out.newLine();
                }
            }
        }
    }

    LinkedHashMap<String, ChatRoom> load(Map<String, User> users) throws IOException {
        LinkedHashMap<String, ChatRoom> rooms = new LinkedHashMap<>();

        if (!Files.exists(filePath)) {
            return rooms;
        }

        for (String line : Files.readAllLines(filePath, StandardCharsets.UTF_8)) {
            String[] parts = line.split("\t", -1);

            if (parts[0].equals("ROOM")) {
                ChatRoom room = new ChatRoom(parts[1], decode(parts[2]));
                for (String id : decodeList(parts[3])) {
                    User member = users.get(id);
                    if (member != null) {
                        room.members.add(member);
                    }
                }
                rooms.put(room.roomId, room);
            } else if (parts[0].equals("MSG")) {
                ChatRoom room = rooms.get(parts[1]);
                ChatMessage msg = new ChatMessage(Integer.parseInt(parts[2]), parts[3],
                        decode(parts[4]), decode(parts[5]), parts[6], decode(parts[7]));
                msg.readUserIds.addAll(decodeList(parts[8]));
                room.messages.add(msg);
                room.nextMsgId = msg.msgId + 1;
            }
        }

        return rooms;
    }

    private String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private String decode(String value) {
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private String encodeList(Collection<String> values) {
        ArrayList<String> encoded = new ArrayList<>();
        for (String value : values) {
            encoded.add(encode(value));
        }
        return String.join(",", encoded);
    }

    private ArrayList<String> decodeList(String value) {
        ArrayList<String> decoded = new ArrayList<>();
        if (value.isEmpty()) {
            return decoded;
        }
        for (String part : value.split(",")) {
            decoded.add(decode(part));
        }
        return decoded;
    }
}

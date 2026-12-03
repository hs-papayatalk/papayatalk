package server;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UserStore {
    private static final String FILE_HEADER = "PAPAYA_USERS_V1";

    private final Path filePath;

    public UserStore(Path filePath) {
        this.filePath = filePath.toAbsolutePath().normalize();
    }

    public Path getFilePath() {
        return filePath;
    }

    public Map<String, User> load() throws IOException {
        Map<String, User> loadedUsers = new HashMap<>();

        if (!Files.exists(filePath)) {
            return loadedUsers;
        }

        List<String> lines =
                Files.readAllLines(filePath, StandardCharsets.UTF_8);

        if (lines.isEmpty() || !FILE_HEADER.equals(lines.get(0))) {
            throw new IOException("회원 저장 파일의 형식이 올바르지 않습니다.");
        }

        for (int i = 1; i < lines.size(); i++) {
            String[] parts = lines.get(i).split("\t", -1);

            if (parts[0].equals("USER")) {
                if (parts.length != 4) {
                    throw new IOException(
                            (i + 1) + "번째 줄의 회원 정보가 올바르지 않습니다.");
                }

                String id = decode(parts[1]);
                String pw = decode(parts[2]);
                String name = decode(parts[3]);

                if (id.trim().isEmpty()
                        || pw.isEmpty()
                        || name.trim().isEmpty()) {
                    throw new IOException("저장 파일에 빈 회원 정보가 있습니다.");
                }

                if (loadedUsers.containsKey(id)) {
                    throw new IOException("저장 파일에 중복된 회원이 있습니다.");
                }

                loadedUsers.put(id, new User(id, pw, name));
            } else if (parts[0].equals("FRIEND")
                    || parts[0].equals("REQUEST")) {
                if (parts.length != 3) {
                    throw new IOException(
                            (i + 1) + "번째 줄의 관계 정보가 올바르지 않습니다.");
                }
            } else {
                throw new IOException(
                        (i + 1) + "번째 줄에 알 수 없는 데이터가 있습니다.");
            }
        }

        for (int i = 1; i < lines.size(); i++) {
            String[] parts = lines.get(i).split("\t", -1);

            if (parts[0].equals("USER")) {
                continue;
            }

            String ownerId = decode(parts[1]);
            String otherId = decode(parts[2]);

            User owner = loadedUsers.get(ownerId);
            User other = loadedUsers.get(otherId);

            if (owner == null || other == null) {
                throw new IOException(
                        "저장 파일의 관계 정보에 존재하지 않는 회원이 있습니다.");
            }

            if (owner == other) {
                throw new IOException(
                        "저장 파일에 자기 자신과의 친구 관계 또는 요청이 있습니다.");
            }

            if (parts[0].equals("FRIEND")) {
                owner.friends.add(other);
            } else {
                owner.friendRequests.add(other);
            }
        }

        for (User user : loadedUsers.values()) {
            for (User friend : user.friends) {
                if (!friend.friends.contains(user)) {
                    throw new IOException(
                            "저장 파일의 양쪽 친구 관계가 일치하지 않습니다.");
                }
            }

            for (User requester : user.friendRequests) {
                if (user.friends.contains(requester)) {
                    throw new IOException(
                            "이미 친구인 회원의 대기 요청이 저장되어 있습니다.");
                }

                if (requester.friendRequests.contains(user)) {
                    throw new IOException(
                            "서로 반대 방향의 친구 요청이 저장되어 있습니다.");
                }
            }
        }

        return loadedUsers;
    }

    public void save(Map<String, User> users) throws IOException {
        Files.createDirectories(filePath.getParent());

        Path tempPath = filePath.resolveSibling(
                filePath.getFileName().toString() + ".tmp");

        try (BufferedWriter out = Files.newBufferedWriter(
                tempPath, StandardCharsets.UTF_8)) {

            out.write(FILE_HEADER);
            out.newLine();

            for (User user : users.values()) {
                out.write(String.join(
                        "\t",
                        "USER",
                        encode(user.id),
                        encode(user.pw),
                        encode(user.name)));
                out.newLine();
            }

            for (User user : users.values()) {
                for (User friend : user.friends) {
                    out.write(String.join(
                            "\t",
                            "FRIEND",
                            encode(user.id),
                            encode(friend.id)));
                    out.newLine();
                }

                for (User requester : user.friendRequests) {
                    out.write(String.join(
                            "\t",
                            "REQUEST",
                            encode(user.id),
                            encode(requester.id)));
                    out.newLine();
                }
            }
        }

        try {
            Files.move(
                    tempPath,
                    filePath,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(
                    tempPath,
                    filePath,
                    StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private String encode(String value) {
        return Base64.getEncoder().encodeToString(
                value.getBytes(StandardCharsets.UTF_8));
    }

    private String decode(String value) throws IOException {
        try {
            byte[] bytes = Base64.getDecoder().decode(value);
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new IOException(
                    "저장 파일의 문자열 데이터가 올바르지 않습니다.", e);
        }
    }
}
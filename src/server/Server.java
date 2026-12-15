package server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Server {
    static final int DEFAULT_PORT = 2000;

    ServerSocket serverSocket;

    ConcurrentHashMap<String, User> users =new ConcurrentHashMap<>();

    ConcurrentHashMap<String, UserThread> onlineUsers =new ConcurrentHashMap<>();

    final UserStore userStore = new UserStore(Paths.get("data", "papaya-users.txt"));
    final RoomStore roomStore = new RoomStore(Paths.get("data", "papaya-rooms.txt"));
    final RoomService roomService = new RoomService(this);
    final MiniGameService miniGameService = new MiniGameService(this);

    public static void main(String[] args) throws IOException {
        int port = args.length > 0? Integer.parseInt(args[0]): DEFAULT_PORT;

        new Server().start(port);
    }

    void start(int port) throws IOException {
        System.out.println("저장 파일 위치: " + userStore.getFilePath());
        System.out.println("채팅 저장 파일 위치: " + roomStore.getFilePath());

        loadData();

        serverSocket = new ServerSocket(port);

        System.out.printf("서버 시작 (포트: %d, 복구한 회원 수: %d, 복구한 채팅방 수: %d)%n",
                port, users.size(), roomService.rooms.size());

        while (true) {
            Socket socket = serverSocket.accept();

            System.out.printf("새 연결: %s%n", socket);

            try {
                new UserThread(this, socket).start();
            } catch (IOException e) {
                try {
                    socket.close();
                } catch (IOException closeError) {
                    System.err.println("소켓 종료 실패: " + closeError.getMessage());
                }

                System.err.println("클라이언트 연결 준비 실패: " + e.getMessage());
            }
        }
    }

    synchronized void loadData() throws IOException {
        Map<String, User> loadedUsers = userStore.load();

        users.clear();
        users.putAll(loadedUsers);

        roomService.loadRooms();
    }

    synchronized void saveData() throws IOException {
        userStore.save(users);
    }

    void sendTo(User user, Object... args) {
        UserThread thread = onlineUsers.get(user.id);

        if (thread != null) {
            thread.send(args);
        }
    }

    void sendFriendList(User user) {
        ArrayList<String> args = new ArrayList<>();
        args.add("/friend_list");

        for (User friend : user.friends) {
            args.add(friend.id);
            args.add(friend.name);
        }

        sendTo(user, args.toArray());
    }
}
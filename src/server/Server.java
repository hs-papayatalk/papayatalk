package server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

public class Server {
    static final int DEFAULT_PORT = 2000;

    ServerSocket serverSocket;
    ConcurrentHashMap<String, User> users = new ConcurrentHashMap<>();
    ConcurrentHashMap<String, UserThread> onlineUsers = new ConcurrentHashMap<>();
    RoomService roomService = new RoomService(this);

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        new Server().start(port);
    }

    void start(int port) throws IOException {
        serverSocket = new ServerSocket(port);
        System.out.printf("서버 시작 (포트: %d)\n", port);
        while (true) {
            Socket socket = serverSocket.accept();
            System.out.printf("새 연결: %s\n", socket);
            new UserThread(this, socket).start();
        }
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

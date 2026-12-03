package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class UserThread extends Thread {
    Server server;
    Socket socket;
    BufferedReader reader;
    PrintWriter writer;
    User user;

    UserThread(Server server, Socket socket) throws IOException {
        this.server = server;
        this.socket = socket;
        // 환경별 인코딩 차이에 따른 한글 깨짐 방지
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    // 단체 채팅·알림 동시 전송 시 패킷 섞임 방지
    synchronized void send(Object... args) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < args.length; i++) {
            sb.append(args[i]);
            if (i < args.length - 1) {
                sb.append("\t");
            }
        }
        String cmd = sb.toString();
        writer.println(cmd);
        System.out.printf("[send -> %s] %s\n", user, cmd);
    }

    @Override
    public void run() {
        try {
            String cmd;
            while ((cmd = reader.readLine()) != null) {
                System.out.printf("[recv <- %s] %s\n", user, cmd);
                String[] args = cmd.split("\t", -1);

                switch (args[0]) {
                    case "/signup":
                        handleSignup(args);
                        break;
                    case "/login":
                        handleLogin(args);
                        break;
                    case "/quit":
                        return;
                    case "/friend_req":
                        handleFriendReq(args);
                        break;
                    case "/friend_res":
                        handleFriendRes(args);
                        break;
                    case "/friend_del":
                        handleFriendDel(args);
                        break;
                    case "/create_room":
                        server.roomService.handleCreateRoom(this, args);
                        break;
                    case "/invite":
                        server.roomService.handleInvite(this, args);
                        break;
                    case "/leave":
                        server.roomService.handleLeave(this, args);
                        break;
                    case "/chat":
                        server.roomService.handleChat(this, args);
                        break;
                    case "/history_req":
                        server.roomService.handleHistoryReq(this, args);
                        break;
                    case "/read":
                        server.roomService.handleRead(this, args);
                        break;
                }
            }
            System.out.printf("연결 끊김: %s\n", socket);
        } catch (IOException e) {
            System.out.printf("연결 끊김: %s\n", socket);
        } finally {
            logout();
        }
    }

    void handleSignup(String[] args) {
        String id = args[1];
        String pw = args[2];
        String name = args[3];
        if (id.isEmpty() || pw.isEmpty() || name.isEmpty()) {
            send("/error", "/signup", "빈 칸 없이 입력해 주세요");
            return;
        }
        if (server.users.putIfAbsent(id, new User(id, pw, name)) != null) {
            send("/error", "/signup", "이미 존재하는 아이디");
            return;
        }
        send("/ok", "/signup");
    }

    void handleLogin(String[] args) {
        String id = args[1];
        String pw = args[2];
        User user = server.users.get(id);
        if (user == null || !user.pw.equals(pw)) {
            send("/error", "/login", "아이디 또는 비밀번호가 틀림");
            return;
        }
        if (server.onlineUsers.putIfAbsent(user.id, this) != null) {
            send("/error", "/login", "이미 접속 중인 아이디");
            return;
        }
        this.user = user;
        send("/ok", "/login", user.name);
        System.out.printf("%s 로그인. 현재 접속자 수: %d\n", user, server.onlineUsers.size());

        server.sendFriendList(user);
        for (User requester : user.friendRequests) {
            send("/friend_notify", requester.id, requester.name);
        }
        server.roomService.onLogin(user);
    }

    void handleFriendReq(String[] args) {
        User target = server.users.get(args[1]);
        if (target == null || target == user) {
            send("/error", "/friend_req", "추가할 수 없는 아이디");
            return;
        }
        if (user.friends.contains(target)) {
            send("/error", "/friend_req", "이미 친구인 아이디");
            return;
        }
        if (user.friendRequests.contains(target)) {
            send("/error", "/friend_req", "이미 나에게 친구 요청을 보낸 아이디");
            return;
        }
        target.friendRequests.add(user);
        send("/ok", "/friend_req");
        server.sendTo(target, "/friend_notify", user.id, user.name);
    }

    void handleFriendRes(String[] args) {
        User requester = server.users.get(args[1]);
        String answer = args[2];
        if (requester == null || !user.friendRequests.remove(requester)) {
            send("/error", "/friend_res", "받은 적 없는 친구 요청");
            return;
        }
        if (answer.equals("accept")) {
            user.friends.add(requester);
            requester.friends.add(user);
            server.sendFriendList(user);
            server.sendFriendList(requester);
        }
    }

    void handleFriendDel(String[] args) {
        if (user == null) {
            return;
        }
        User target = server.users.get(args[1]);
        if (target == null || !user.friends.remove(target)) {
            send("/error", "/friend_del", "친구 목록에 없는 아이디");
            return;
        }
        target.friends.remove(user);
        send("/ok", "/friend_del");
        server.sendFriendList(user);
        server.sendFriendList(target);
    }

    void logout() {
        if (user != null) {
            server.onlineUsers.remove(user.id, this);
            System.out.printf("%s 로그아웃. 현재 접속자 수: %d\n", user, server.onlineUsers.size());
            user = null;
        }
        try {
            socket.close();
        } catch (IOException e) {
        }
    }
}

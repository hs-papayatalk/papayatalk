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

        // OS별 기본 인코딩 차이 인한 한글 깨짐 방지
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

        writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    synchronized void send(Object... args) {
        StringBuilder cmd = new StringBuilder();

        for (int i = 0; i < args.length; i++) {
            if (i > 0) {
                cmd.append('\t');
            }

            cmd.append(args[i]);
        }

        writer.println(cmd.toString());

        if (args.length > 0) {
            System.out.printf("[send] %s%n", args[0]);
        }
    }

    @Override
    public void run() {
        try {
            String cmd;

            while ((cmd = reader.readLine()) != null) {
                String[] args = cmd.split("\t", -1);

                System.out.printf("[recv] %s%n", args[0]);

                if (args[0].equals("/quit")) {
                    break;
                }

                synchronized (server) {
                    handleCommand(args);
                }
            }
        } catch (IOException e) {
            System.out.println("연결 종료: " + e.getMessage());
        } finally {
            logout();
        }
    }

    void handleCommand(String[] args) {
        String command = args[0];

        if (!command.equals("/signup")&& !command.equals("/login") && user == null) {
            send("/error", command, "로그인 후 이용해 주세요.");
            return;
        }

        switch (command) {
            case "/signup":
                handleSignup(args);
                break;

            case "/login":
                handleLogin(args);
                break;

            case "/user_search":
                handleUserSearch(args);
                break;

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

            case "/chat":
                server.roomService.handleChat(this, args);
                break;

            case "/read":
                server.roomService.handleRead(this, args);
                break;

            case "/history_req":
                server.roomService.handleHistoryReq(this, args);
                break;

            case "/game_start":
                server.miniGameService.handleGameStart(this, args);
                break;

            case "/game_word":
                server.miniGameService.handleGameWord(this, args);
                break;

            case "/invite":
                server.roomService.handleInvite(this, args);
                break;

            case "/leave":
                server.roomService.handleLeave(this, args);
                break;

            default:
                send("/error", command, "알 수 없는 명령어입니다.");
        }
    }

    boolean checkLength(String[] args, int expected) {
        if (args.length != expected) {
            send("/error",args[0],"메시지 형식이 올바르지 않습니다.");
            return false;
        }

        return true;
    }

    boolean saveChanges() {
        try {
            server.saveData();
            return true;
        } catch (IOException e) {
            System.err.println("데이터 저장 실패: " + e.getMessage());
            return false;
        }
    }

    void sendSaveError(String command) {
        send("/error", command,"데이터를 저장하지 못해 작업을 취소했습니다. 잠시 후 다시 시도해 주세요.");
    }

    void handleSignup(String[] args) {
        if (!checkLength(args, 4)) {
            return;
        }

        if (user != null) {
            send("/error","/signup", "로그인 상태에서는 회원가입할 수 없습니다.");
            return;
        }

        String id = args[1];
        String pw = args[2];
        String name = args[3];

        if (id.trim().isEmpty()|| pw.isEmpty()|| name.trim().isEmpty()) {
            send("/error", "/signup", "빈 칸 없이 입력해 주세요.");
            return;
        }

        User newUser = new User(id, pw, name);

        if (server.users.putIfAbsent(id, newUser) != null) {
            send("/error","/signup","이미 존재하는 아이디입니다.");
            return;
        }

        if (!saveChanges()) {
            server.users.remove(id, newUser);
            sendSaveError("/signup");
            return;
        }

        send("/ok", "/signup");
    }

    void handleLogin(String[] args) {
        if (!checkLength(args, 3)) {
            return;
        }

        if (this.user != null) {
            send("/error","/login","이미 로그인한 연결입니다.");
            return;
        }

        String id = args[1];
        String pw = args[2];

        User loginUser = server.users.get(id);

        if (loginUser == null || !loginUser.pw.equals(pw)) {
            send(
                    "/error",
                    "/login",
                    "아이디 또는 비밀번호가 틀립니다.");
            return;
        }

        if (server.onlineUsers.putIfAbsent(
                loginUser.id, this) != null) {
            send("/error","/login","이미 접속 중인 아이디입니다.");
            return;
        }

        this.user = loginUser;

        send("/ok", "/login", user.name);

        System.out.printf("%s 로그인. 현재 접속자 수: %d%n", user.id, server.onlineUsers.size());

        server.sendFriendList(user);

        for (User requester : user.friendRequests) {
            send("/friend_notify",requester.id, requester.name);
        }

        // 로그인할 때 들어가 있던 채팅방 목록도 함께 전송
        server.roomService.sendUserRooms(user);
    }

    void handleUserSearch(String[] args) {
        if (!checkLength(args, 2)) {
            return;
        }

        String targetId = args[1];

        if (targetId.trim().isEmpty()) {
            send("/error","/user_search","검색할 아이디를 입력해 주세요.");
            return;
        }

        User target = server.users.get(targetId);

        if (target == null) {
            send("/error", "/user_search", "존재하지 않는 아이디입니다.");
            return;
        }

        if (target == user) {
            send("/error", "/user_search","자기 자신은 친구로 추가할 수 없습니다.");
            return;
        }

        send("/user_search_result",target.id, target.name);
    }

    void handleFriendReq(String[] args) {
        if (!checkLength(args, 2)) {
            return;
        }

        User target = server.users.get(args[1]);

        if (target == null || target == user) {
            send("/error", "/friend_req", "추가할 수 없는 아이디입니다.");
            return;
        }

        if (user.friends.contains(target)) {
            send("/error","/friend_req","이미 친구인 아이디입니다.");
            return;
        }

        if (user.friendRequests.contains(target)) {
            send("/error","/friend_req","상대방이 먼저 요청했습니다. 받은 요청에서 수락해 주세요.");
            return;
        }

        if (!target.friendRequests.add(user)) {
            send("/error", "/friend_req","이미 친구 요청을 보냈습니다.");
            return;
        }

        if (!saveChanges()) {
            target.friendRequests.remove(user);
            sendSaveError("/friend_req");
            return;
        }

        send("/ok", "/friend_req");

        server.sendTo( target,"/friend_notify",user.id,user.name);
    }

    void handleFriendRes(String[] args) {
        if (!checkLength(args, 3)) {
            return;
        }

        User requester = server.users.get(args[1]);
        String answer = args[2];

        if (!answer.equals("accept")&& !answer.equals("reject")) {
            send( "/error","/friend_res", "응답은 accept 또는 reject여야 합니다.");
            return;
        }

        if (requester == null|| !user.friendRequests.remove(requester)) {
            send("/error", "/friend_res","받은 적 없거나 이미 처리한 친구 요청입니다.");
            return;
        }

        boolean accepted = answer.equals("accept");
        boolean addedToUser = false;
        boolean addedToRequester = false;

        if (accepted) {
            addedToUser = user.friends.add(requester);
            addedToRequester = requester.friends.add(user);
        }

        if (!saveChanges()) {
            user.friendRequests.add(requester);

            if (addedToUser) {
                user.friends.remove(requester);
            }

            if (addedToRequester) {
                requester.friends.remove(user);
            }

            sendSaveError("/friend_res");
            return;
        }

        send("/ok","/friend_res",requester.id, answer);

        if (accepted) {
            server.sendFriendList(user);
            server.sendFriendList(requester);
        }
    }

    void handleFriendDel(String[] args) {
        if (!checkLength(args, 2)) {
            return;
        }

        User target = server.users.get(args[1]);

        if (target == null || !user.friends.remove(target)) {
            send("/error", "/friend_del", "친구 목록에 없는 아이디입니다.");
            return;
        }

        boolean removedFromTarget = target.friends.remove(user);

        // 파일 저장 실패 시 메모리 상태를 원래대로 복구
        if (!saveChanges()) {
            user.friends.add(target);

            if (removedFromTarget) {
                target.friends.add(user);
            }

            sendSaveError("/friend_del");
            return;
        }

        send("/ok", "/friend_del", target.id);
        server.sendFriendList(user);
        server.sendFriendList(target);
    }

    void logout() {
        synchronized (server) {
            if (user != null) {
                server.onlineUsers.remove(user.id, this);
                server.miniGameService.handleUserDisconnect(user);

                System.out.printf("%s 로그아웃. 현재 접속자 수: %d%n", user.id, server.onlineUsers.size());
            }
        }

        try {
            socket.close();
        } catch (IOException e) {
            System.err.println("소켓 종료 실패: " + e.getMessage());
        }
    }
}
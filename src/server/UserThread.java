package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class UserThread extends Thread {
    Server server;
    Socket socket;
    BufferedReader reader;
    PrintWriter writer;
    String loginId;

    UserThread(Server server, Socket socket) throws IOException {
        this.server = server;
        this.socket = socket;
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        writer = new PrintWriter(socket.getOutputStream(), true);
    }

    void send(Object... args) {
        String cmd = "";
        for (int i = 0; i < args.length; i++) {
            cmd += args[i];
            if (i < args.length - 1) {
                cmd += "\t";
            }
        }
        writer.println(cmd);
        System.out.printf("[send -> %s] %s\n", loginId, cmd);
    }

    @Override
    public void run() {
        try {
            String cmd;
            while ((cmd = reader.readLine()) != null) {
                System.out.printf("[recv <- %s] %s\n", loginId, cmd);
                String[] args = cmd.split("\t", -1);

                switch (args[0]) {
                    case "/signup":
                        handleSignup(args);
                        break;
                    case "/login":
                        handleLogin(args);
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
        loginId = user.id;
        send("/ok", "/login", user.name);
        System.out.printf("%s 로그인. 현재 접속자 수: %d\n", loginId, server.onlineUsers.size());
    }

    void logout() {
        if (loginId != null) {
            server.onlineUsers.remove(loginId);
            System.out.printf("%s 로그아웃. 현재 접속자 수: %d\n", loginId, server.onlineUsers.size());
        }
        try {
            socket.close();
        } catch (IOException e) {
        }
    }
}

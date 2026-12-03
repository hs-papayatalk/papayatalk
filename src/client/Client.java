package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class Client {
    static final String DEFAULT_HOST = "127.0.0.1";
    static final int DEFAULT_PORT = 2000;

    Socket socket;
    BufferedReader reader;
    PrintWriter writer;
    boolean closing;
    String name;

    LinkedHashMap<String, String> friendMap = new LinkedHashMap<>();
    LinkedHashMap<String, String> roomTitles = new LinkedHashMap<>();
    LinkedHashMap<String, String> roomMembers = new LinkedHashMap<>();
    LinkedHashMap<String, String> roomLastMsg = new LinkedHashMap<>();
    HashMap<String, ChatRoomFrame> roomFrames = new HashMap<>();

    LoginFrame loginFrame;
    SignupDialog signupDialog;
    MainFrame mainFrame;

    public static void main(String[] args) throws IOException {
        String host = args.length > 0 ? args[0] : DEFAULT_HOST;
        int port = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_PORT;
        new Client().start(host, port);
    }

    void start(String host, int port) throws IOException {
        socket = new Socket(host, port);
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        new ListenThread().start();

        SwingUtilities.invokeLater(() -> {
            loginFrame = new LoginFrame(this);
            loginFrame.setVisible(true);
        });
    }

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
        System.out.printf("[send] %s\n", cmd);
    }

    void quit() {
        if (closing) {
            return;
        }
        closing = true;
        send("/quit");
        try {
            socket.close();
        } catch (IOException e) {
        }
    }

    class ListenThread extends Thread {
        @Override
        public void run() {
            try {
                String cmd;
                while ((cmd = reader.readLine()) != null) {
                    System.out.printf("[recv] %s\n", cmd);
                    String[] args = cmd.split("\t", -1);
                    // UI 갱신 순서와 스레드 안전성 보장
                    SwingUtilities.invokeLater(() -> handlePacket(args));
                }
            } catch (IOException e) {
            }
            System.out.println("서버 연결 끊김");
        }
    }

    void handlePacket(String[] args) {
        switch (args[0]) {
            case "/ok":
                handleOk(args);
                break;
            case "/error":
                String reason = args[2];
                JOptionPane.showMessageDialog(null, reason);
                break;
            case "/friend_list":
                handleFriendList(args);
                break;
            case "/friend_notify":
                handleFriendNotify(args);
                break;
            case "/room_info":
                handleRoomInfo(args);
                break;
            case "/chat_recv":
                handleChatRecv(args);
                break;
            case "/history_res":
                handleHistoryRes(args);
                break;
            case "/read_update":
                handleReadUpdate(args);
                break;
        }
    }

    void handleOk(String[] args) {
        String request = args[1];
        switch (request) {
            case "/signup":
                signupDialog.dispose();
                JOptionPane.showMessageDialog(loginFrame, "회원가입 완료! 로그인해 주세요.");
                break;
            case "/login":
                name = args[2];
                loginFrame.dispose();
                mainFrame = new MainFrame(this);
                mainFrame.setVisible(true);
                break;
            case "/create_room":
                if (args.length > 2) {
                    openRoom(args[2]);
                }
                break;
            case "/leave":
                if (args.length > 2) {
                    removeRoom(args[2]);
                }
                break;
        }
    }

    void handleFriendList(String[] args) {
        friendMap.clear();
        mainFrame.friendModel.clear();
        for (int i = 1; i + 1 < args.length; i += 2) {
            String id = args[i];
            String friendName = args[i + 1];
            friendMap.put(id, friendName);
            mainFrame.friendModel.addElement(friendName + " (" + id + ")");
        }
    }

    void handleFriendNotify(String[] args) {
        String id = args[1];
        if (!mainFrame.requestModel.contains(id)) {
            mainFrame.requestModel.addElement(id);
        }
    }

    void handleRoomInfo(String[] args) {
        String roomId = args[1];
        String title = args[2];
        String members = args[3];
        roomTitles.put(roomId, title);
        roomMembers.put(roomId, members);
        if (mainFrame != null) {
            mainFrame.refreshRooms();
        }
        ChatRoomFrame frame = roomFrames.get(roomId);
        if (frame != null) {
            frame.updateHeader(title, members);
        }
    }

    void handleChatRecv(String[] args) {
        String roomId = args[1];
        String type = args[2];
        int msgId = Integer.parseInt(args[3]);
        String sender = args[4];
        String time = args[5];
        int unread = Integer.parseInt(args[6]);
        String content = args[7];

        roomLastMsg.put(roomId, type.equals("sys") ? content : sender + ": " + content);
        if (mainFrame != null) {
            mainFrame.refreshRooms();
        }

        ChatRoomFrame frame = roomFrames.get(roomId);
        if (frame != null) {
            frame.appendMessage(msgId, type, sender, time, unread, content);
            if (!type.equals("sys")) {
                send("/read", roomId, msgId);
            }
        }
    }

    void handleHistoryRes(String[] args) {
        String roomId = args[1];
        String[] seq = args[2].split("/");
        int cur = Integer.parseInt(seq[0]);
        int total = Integer.parseInt(seq[1]);
        String type = args[3];
        int msgId = Integer.parseInt(args[4]);
        String sender = args[5];
        String time = args[6];
        int unread = Integer.parseInt(args[7]);
        String content = args[8];

        ChatRoomFrame frame = roomFrames.get(roomId);
        if (frame != null) {
            frame.appendMessage(msgId, type, sender, time, unread, content);
            // 마지막 과거 기록 수신 시점까지 읽음 처리 전송
            if (cur == total) {
                send("/read", roomId, msgId);
            }
        }
    }

    void handleReadUpdate(String[] args) {
        String roomId = args[1];
        int msgId = Integer.parseInt(args[2]);
        int unread = Integer.parseInt(args[3]);
        ChatRoomFrame frame = roomFrames.get(roomId);
        if (frame != null) {
            frame.updateUnread(msgId, unread);
        }
    }

    void openRoom(String roomId) {
        ChatRoomFrame existing = roomFrames.get(roomId);
        if (existing != null) {
            existing.toFront();
            return;
        }
        String title = roomTitles.getOrDefault(roomId, "채팅방 " + roomId);
        String members = roomMembers.getOrDefault(roomId, "");
        ChatRoomFrame frame = new ChatRoomFrame(this, roomId, title, members);
        roomFrames.put(roomId, frame);
        frame.setVisible(true);
        send("/history_req", roomId);
    }

    void removeRoom(String roomId) {
        roomTitles.remove(roomId);
        roomMembers.remove(roomId);
        roomLastMsg.remove(roomId);
        ChatRoomFrame frame = roomFrames.remove(roomId);
        if (frame != null) {
            frame.dispose();
        }
        if (mainFrame != null) {
            mainFrame.refreshRooms();
        }
    }
}

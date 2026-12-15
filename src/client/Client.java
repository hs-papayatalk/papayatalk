package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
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
    String id;
    String pendingLoginId;
    String name;

    volatile boolean connected;
    volatile boolean closing;

    LoginFrame loginFrame;
    SignupDialog signupDialog;
    MainFrame mainFrame;
    UserSearchDialog userSearchDialog;
    CreateRoomDialog createRoomDialog;
    InviteDialog inviteDialog;
    LinkedHashMap<String, RoomItem> rooms = new LinkedHashMap<>();
    HashMap<String, ChatRoomFrame> openRooms = new HashMap<>();
    final MiniGameController miniGameController = new MiniGameController(this);

    public static void main(String[] args) throws IOException {
        String host = args.length > 0 ? args[0] : DEFAULT_HOST;
        int port = args.length > 1
                ? Integer.parseInt(args[1])
                : DEFAULT_PORT;

        new Client().start(host, port);
    }

    void start(String host, int port) throws IOException {
        socket = new Socket(host, port);
        // 서버와 동일하게 UTF-8 인코딩을 명시해 한글 깨짐 방지
        reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        writer = new PrintWriter(
                new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        connected = true;

        SwingUtilities.invokeLater(() -> {
            loginFrame = new LoginFrame(this);
            loginFrame.setVisible(true);
            new ListenThread().start();
        });
    }

    synchronized boolean send(Object... args) {
        if (!connected) {
            JOptionPane.showMessageDialog(
                    null,
                    "서버와 연결되어 있지 않습니다. 프로그램을 다시 실행해 주세요.");
            return false;
        }

        StringBuilder cmd = new StringBuilder();

        for (int i = 0; i < args.length; i++) {
            String value = String.valueOf(args[i]);

            if (value.contains("\t")
                    || value.contains("\r")
                    || value.contains("\n")) {
                JOptionPane.showMessageDialog(
                        null,
                        "입력값에 탭이나 줄바꿈을 사용할 수 없습니다.");
                return false;
            }

            if (i > 0) {
                cmd.append('\t');
            }

            cmd.append(value);
        }

        // 로그인 요청 보낼 때 입력한 아이디를 기억해 두었다가 성공 시 저장
        if (args.length >= 2 && "/login".equals(args[0])) {
            pendingLoginId = String.valueOf(args[1]);
        }

        writer.println(cmd.toString());

        if (writer.checkError()) {
            connected = false;

            try {
                socket.close();
            } catch (IOException e) {
                System.err.println("소켓 종료 오류: " + e.getMessage());
            }

            return false;
        }

        if (args.length > 0) {
            System.out.printf("[send] %s%n", args[0]);
        }

        return true;
    }

    // 정상 종료 시 서버에 /quit을 보내고 소켓 정리
    void quit() {
        if (closing) {
            return;
        }
        closing = true;
        closeAllChatRooms();
        if (connected) {
            send("/quit");
        }
        connected = false;
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("소켓 종료 오류: " + e.getMessage());
        }
    }

    class ListenThread extends Thread {
        @Override
        public void run() {
            try {
                String cmd;

                while ((cmd = reader.readLine()) != null) {
                    String[] args = cmd.split("\t", -1);

                    SwingUtilities.invokeLater(
                            () -> handleServerMessage(args));
                }
            } catch (IOException e) {
                System.out.println(
                        "서버 통신 종료: " + e.getMessage());
            } finally {
                connected = false;

                try {
                    socket.close();
                } catch (IOException e) {
                    System.err.println(
                            "소켓 종료 오류: " + e.getMessage());
                }

                if (!closing) {
                    SwingUtilities.invokeLater(() -> {
                        if (userSearchDialog != null) {
                            userSearchDialog.showError(
                                    "서버 연결이 끊겼습니다.");
                            userSearchDialog.dispose();
                        }
                        if (createRoomDialog != null) {
                            createRoomDialog.dispose();
                        }
                        if (inviteDialog != null) {
                            inviteDialog.dispose();
                        }
                        closeAllChatRooms();

                        JOptionPane.showMessageDialog(
                                null,
                                "서버 연결이 끊겼습니다. 프로그램을 다시 실행해 주세요.");
                    });
                }
            }
        }
    }

    void handleServerMessage(String[] args) {
        switch (args[0]) {
            case "/ok":
                if (args.length >= 2) {
                    handleOk(args);
                }
                break;

            case "/error":
                if (args.length >= 3) {
                    if (args[1].equals("/user_search")
                            && userSearchDialog != null) {
                        userSearchDialog.showError(args[2]);
                    } else {
                        if (args[1].equals("/create_room")
                                && createRoomDialog != null) {
                            createRoomDialog.onCreateFailed();
                        } else if (args[1].equals("/invite")
                                && inviteDialog != null) {
                            inviteDialog.onInviteFailed();
                        }
                        JOptionPane.showMessageDialog(null, args[2]);
                    }
                }
                break;

            case "/friend_list":
                if (mainFrame != null
                        && args.length % 2 == 1) {
                    handleFriendList(args);
                }
                break;

            case "/friend_notify":
                if (mainFrame != null && args.length >= 3) {
                    handleFriendNotify(args);
                }
                break;

            case "/user_search_result":
                if (args.length == 3
                        && userSearchDialog != null) {
                    userSearchDialog.showResult(args[1], args[2]);
                }
                break;

            case "/room_info":
                if (mainFrame != null && args.length == 4) {
                    handleRoomInfo(args);
                }
                break;

            case "/chat_recv":
                if (mainFrame != null && args.length == 8) {
                    handleChatRecv(args);
                }
                break;

            case "/history_res":
                if (mainFrame != null && args.length == 9) {
                    handleHistoryRes(args);
                }
                break;

            case "/read_update":
                if (args.length == 4) {
                    handleReadUpdate(args);
                }
                break;

            case "/game_event":
                miniGameController.handleGameEvent(args);
                break;

            case "/game_result":
                miniGameController.handleGameResult(args);
                break;

            default:
                System.out.println(
                        "처리하지 않은 명령어: " + args[0]);
        }
    }

    void handleOk(String[] args) {
        String request = args[1];

        switch (request) {
            case "/signup":
                if (signupDialog != null) {
                    signupDialog.dispose();
                }

                JOptionPane.showMessageDialog(
                        loginFrame,
                        "회원가입 완료! 로그인해 주세요.");
                break;

            case "/login":
                if (args.length != 3 || mainFrame != null) {
                    return;
                }

                id = pendingLoginId;
                name = args[2];
                loginFrame.dispose();
                mainFrame = new MainFrame(this);
                mainFrame.setVisible(true);
                break;

            case "/friend_req":
                JOptionPane.showMessageDialog(
                        mainFrame,
                        "친구 요청을 보냈습니다.");
                break;

            case "/friend_res":
                if (args.length == 4 && mainFrame != null) {
                    mainFrame.requestModel.removeElement(args[2]);
                }
                break;

            case "/friend_del":
                JOptionPane.showMessageDialog(
                        mainFrame,
                        "친구를 삭제했습니다.");
                break;

            case "/create_room":
                if (createRoomDialog != null) {
                    createRoomDialog.onCreateSuccess();
                }
                if (mainFrame != null) {
                    mainFrame.showRoomTab();
                }
                break;

            case "/invite":
                if (inviteDialog != null) {
                    inviteDialog.onInviteSuccess();
                }
                break;

            case "/leave":
                if (args.length >= 3) {
                    handleLeaveOk(args[2]);
                }
                break;
        }
    }

    void handleFriendList(String[] args) {
        mainFrame.friendModel.clear();
        mainFrame.friendIds.clear();

        for (int i = 1; i < args.length; i += 2) {
            String id = args[i];
            String nickname = args[i + 1];

            mainFrame.friendIds.add(id);
            mainFrame.friendModel.addElement(
                    nickname + " (" + id + ")");
        }
    }

    void handleFriendNotify(String[] args) {
        String id = args[1];

        if (!mainFrame.requestModel.contains(id)) {
            mainFrame.requestModel.addElement(id);
        }
    }

    void openUserSearch(String initialId) {
        if (!connected) {
            JOptionPane.showMessageDialog(
                    mainFrame,
                    "서버와 연결되어 있지 않습니다.");
            return;
        }

        if (userSearchDialog == null) {
            userSearchDialog = new UserSearchDialog(this, mainFrame);
        }

        userSearchDialog.open(initialId);
    }

    // 서버에서 방 정보(/room_info)를 받으면 목록을 갱신하고 화면에 반영
    void handleRoomInfo(String[] args) {
        String roomId = args[1];
        String title = args[2];
        String memberList = args[3];

        RoomItem room = rooms.get(roomId);
        if (room == null) {
            room = new RoomItem(roomId, title, memberList);
            rooms.put(roomId, room);
        } else {
            room.update(title, memberList);
        }

        mainFrame.refreshRoomList(rooms);

        // 이미 열려 있는 채팅방이면 상단 제목·참여자 표시도 함께 갱신
        ChatRoomFrame openFrame = openRooms.get(roomId);
        if (openFrame != null) {
            openFrame.updateRoomInfo(room);
        }
    }

    // 서버에서 채팅 메시지(/chat_recv)를 받으면 목록 미리보기와 열린 채팅창을 갱신
    // 채팅창이 열려 있으면 바로 읽은 것이므로 /read 전송
    void handleChatRecv(String[] args) {
        updateLastMessage(args[1], args[7]);

        if (showMessage(args)) {
            send("/read", args[1], args[3]);
        }
    }

    // 과거 기록(/history_res)은 순번/전체 칸을 빼면 /chat_recv와 같은 형식
    // 마지막 메시지까지 받으면 /read 전송
    void handleHistoryRes(String[] args) {
        String[] msgArgs = {args[0], args[1], args[3], args[4], args[5], args[6], args[7], args[8]};
        showMessage(msgArgs);

        String[] seq = args[2].split("/");
        if (seq.length == 2 && seq[0].equals(seq[1])) {
            updateLastMessage(args[1], args[8]);
            if (openRooms.containsKey(args[1])) {
                send("/read", args[1], args[4]);
            }
        }
    }

    // /read_update\t방번호\t메시지ID\t안읽은수 수신 시 열린 채팅창의 숫자 갱신
    void handleReadUpdate(String[] args) {
        ChatRoomFrame frame = openRooms.get(args[1]);
        if (frame == null) {
            return;
        }

        try {
            frame.updateUnread(Integer.parseInt(args[2]), Integer.parseInt(args[3]));
        } catch (NumberFormatException e) {
            return;
        }
    }

    // 메인 화면 채팅방 목록의 최신 메시지 미리보기 갱신
    void updateLastMessage(String roomId, String data) {
        RoomItem room = rooms.get(roomId);
        if (room != null) {
            room.lastMessage = data;
            mainFrame.refreshRoomList(rooms);
        }
    }

    // /chat_recv 형식 메시지를 열린 채팅창에 출력 (창이 열려 있어 출력했으면 true)
    boolean showMessage(String[] args) {
        ChatRoomFrame frame = openRooms.get(args[1]);
        if (frame == null) {
            return false;
        }

        int msgId;
        int unreadCount;

        try {
            msgId = Integer.parseInt(args[3]);
            unreadCount = Integer.parseInt(args[6]);
        } catch (NumberFormatException e) {
            return false;
        }

        // 발신자 문자열("아이디:닉네임" 또는 "system")을 아이디와 닉네임으로 분리
        String senderField = args[4];
        String senderId = senderField;
        String senderName = senderField;
        int sep = senderField.indexOf(':');
        if (sep > 0) {
            senderId = senderField.substring(0, sep);
            senderName = senderField.substring(sep + 1);
        }

        frame.addMessage(args[2], msgId, senderId, senderName, args[5], unreadCount, args[7]);
        return true;
    }

    // 선택한 채팅방 창을 열거나, 이미 열려 있으면 앞으로 가져오기
    void openChatRoom(String roomId) {
        RoomItem room = rooms.get(roomId);
        if (room == null) {
            return;
        }

        ChatRoomFrame existing = openRooms.get(roomId);
        if (existing != null) {
            existing.toFront();
            existing.requestFocus();
            return;
        }

        ChatRoomFrame frame = new ChatRoomFrame(this, room);
        openRooms.put(roomId, frame);
        if (miniGameController.isActive(roomId)) {
            frame.setGameActive();
        }
        frame.setVisible(true);

        // 창을 새로 열 때마다 서버에 저장된 과거 대화를 불러옴
        send("/history_req", roomId);
    }

    // 채팅창의 [초대] 버튼 클릭 시 아직 방에 없는 친구만 추려서 초대 창 열기
    void openInviteDialog(String roomId) {
        if (!connected) {
            JOptionPane.showMessageDialog(
                    mainFrame,
                    "서버와 연결되어 있지 않습니다.");
            return;
        }

        RoomItem room = rooms.get(roomId);
        if (room == null || mainFrame == null) {
            return;
        }

        ArrayList<String> invitableIds = new ArrayList<>();
        ArrayList<String> invitableLabels = new ArrayList<>();
        int count = Math.min(mainFrame.friendIds.size(), mainFrame.friendModel.getSize());
        for (int i = 0; i < count; i++) {
            String friendId = mainFrame.friendIds.get(i);
            if (!room.memberIds.contains(friendId)) {
                invitableIds.add(friendId);
                invitableLabels.add(mainFrame.friendModel.getElementAt(i));
            }
        }

        ChatRoomFrame anchor = openRooms.get(roomId);
        if (invitableIds.isEmpty()) {
            JOptionPane.showMessageDialog(
                    anchor != null ? anchor : mainFrame,
                    "초대할 수 있는 친구가 없습니다.");
            return;
        }

        if (inviteDialog == null) {
            inviteDialog = new InviteDialog(this, mainFrame);
        }

        inviteDialog.open(roomId, invitableIds, invitableLabels, anchor != null ? anchor : mainFrame);
    }

    // /ok /leave 수신 시 해당 채팅창을 닫고 내 채팅방 목록에서 영구 제거
    void handleLeaveOk(String roomId) {
        ChatRoomFrame frame = openRooms.remove(roomId);
        if (frame != null) {
            frame.dispose();
        }

        if (inviteDialog != null && inviteDialog.isForRoom(roomId)) {
            inviteDialog.setVisible(false);
        }

        rooms.remove(roomId);
        if (mainFrame != null) {
            mainFrame.refreshRoomList(rooms);
        }
    }

    // 채팅창의 X 버튼을 눌러 화면을 닫았을 때 열린 창 목록에서만 제거
    void onChatRoomClosed(String roomId) {
        openRooms.remove(roomId);
    }

    // 프로그램 종료 또는 연결 끊김 시 열려 있는 모든 채팅창 닫기
    void closeAllChatRooms() {
        ArrayList<ChatRoomFrame> frames = new ArrayList<>(openRooms.values());
        openRooms.clear();
        for (ChatRoomFrame frame : frames) {
            frame.dispose();
        }
    }

    // [방 만들기] 버튼을 눌렀을 때 채팅방 만들기 창 열기
    void openCreateRoom() {
        if (!connected) {
            JOptionPane.showMessageDialog(
                    mainFrame,
                    "서버와 연결되어 있지 않습니다.");
            return;
        }

        if (mainFrame == null || mainFrame.friendIds.isEmpty()) {
            JOptionPane.showMessageDialog(
                    mainFrame,
                    "초대할 친구가 없습니다. 먼저 친구를 추가해 주세요.");
            return;
        }

        if (createRoomDialog == null) {
            createRoomDialog = new CreateRoomDialog(this, mainFrame);
        }

        createRoomDialog.open(mainFrame.friendIds, mainFrame.friendModel);
    }
}
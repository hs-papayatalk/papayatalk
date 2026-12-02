package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

import javax.swing.JOptionPane;

public class Client {
    static final String DEFAULT_HOST = "127.0.0.1";
    static final int DEFAULT_PORT = 2000;

    Socket socket;
    BufferedReader reader;
    PrintWriter writer;
    String name;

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
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        writer = new PrintWriter(socket.getOutputStream(), true);
        new ListenThread().start();

        loginFrame = new LoginFrame(this);
        loginFrame.setVisible(true);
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
        System.out.printf("[send] %s\n", cmd);
    }

    class ListenThread extends Thread {
        @Override
        public void run() {
            try {
                String cmd;
                while ((cmd = reader.readLine()) != null) {
                    System.out.printf("[recv] %s\n", cmd);
                    String[] args = cmd.split("\t", -1);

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
                    }
                }
            } catch (IOException e) {
            }
            System.out.println("서버 연결 끊김");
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
        }
    }

    void handleFriendList(String[] args) {
        mainFrame.friendModel.clear();
        for (int i = 1; i < args.length; i += 2) {
            String id = args[i];
            String name = args[i + 1];
            mainFrame.friendModel.addElement(name + " (" + id + ")");
        }
    }

    void handleFriendNotify(String[] args) {
        String id = args[1];
        if (!mainFrame.requestModel.contains(id)) {
            mainFrame.requestModel.addElement(id);
        }
    }
}

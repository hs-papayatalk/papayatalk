package client;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

// 방 제목을 적고 초대할 친구를 골라 서버에 /create_room을 보내는 팝업 창
public class CreateRoomDialog extends JDialog {
    private final Client client;

    private final JTextField titleField = new JTextField();
    private final DefaultListModel<String> selectModel = new DefaultListModel<>();
    private final ArrayList<String> targetFriendIds = new ArrayList<>();
    private final JList<String> friendSelectList = new JList<>(selectModel);
    private final JButton createBtn = new JButton("만들기");

    private boolean creating;

    public CreateRoomDialog(Client client, JFrame owner) {
        super(owner, "채팅방 만들기", false);
        this.client = client;

        setSize(340, 360);
        setResizable(false);
        setDefaultCloseOperation(JDialog.HIDE_ON_CLOSE);
        setLocationRelativeTo(owner);

        // 응답을 기다리다 창을 닫아도 다음에 다시 열 수 있게 상태 초기화
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                creating = false;
                createBtn.setEnabled(true);
            }
        });

        JPanel panel = new JPanel();
        panel.setLayout(null);
        setContentPane(panel);

        JLabel titleLabel = new JLabel("방 제목 (비우면 자동 생성)");
        titleLabel.setBounds(20, 15, 280, 24);
        panel.add(titleLabel);

        titleField.setBounds(20, 42, 285, 30);
        panel.add(titleField);

        JLabel friendLabel = new JLabel("초대할 친구 (Ctrl+클릭으로 여러 명 선택)");
        friendLabel.setBounds(20, 82, 285, 24);
        panel.add(friendLabel);

        friendSelectList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JScrollPane scroll = new JScrollPane(friendSelectList);
        scroll.setBounds(20, 110, 285, 150);
        panel.add(scroll);

        createBtn.setBounds(20, 275, 138, 32);
        panel.add(createBtn);

        JButton cancelBtn = new JButton("취소");
        cancelBtn.setBounds(167, 275, 138, 32);
        panel.add(cancelBtn);

        createBtn.addActionListener(e -> submitCreateRoom());
        titleField.addActionListener(e -> submitCreateRoom());
        cancelBtn.addActionListener(e -> {
            creating = false;
            createBtn.setEnabled(true);
            setVisible(false);
        });
    }

    // 현재 친구 목록을 새로 불러와 창을 초기화하고 화면에 띄움
    public void open(ArrayList<String> friendIds, DefaultListModel<String> friendModel) {
        creating = false;
        titleField.setText("");
        selectModel.clear();
        targetFriendIds.clear();

        int count = Math.min(friendIds.size(), friendModel.getSize());
        for (int i = 0; i < count; i++) {
            targetFriendIds.add(friendIds.get(i));
            selectModel.addElement(friendModel.getElementAt(i));
        }

        friendSelectList.clearSelection();
        createBtn.setEnabled(!targetFriendIds.isEmpty());

        setLocationRelativeTo(getOwner());
        setVisible(true);
        titleField.requestFocusInWindow();
    }

    // 고른 친구들과 방 제목을 묶어서 서버에 /create_room 전송
    private void submitCreateRoom() {
        if (creating) {
            return;
        }

        int[] selectedIndices = friendSelectList.getSelectedIndices();
        if (selectedIndices.length == 0) {
            JOptionPane.showMessageDialog(this, "초대할 친구를 1명 이상 선택해 주세요.");
            return;
        }

        String title = titleField.getText();
        if (title.contains("\t") || title.contains("\r") || title.contains("\n")) {
            JOptionPane.showMessageDialog(this, "방 제목에 탭이나 줄바꿈을 사용할 수 없습니다.");
            return;
        }

        Object[] args = new Object[2 + selectedIndices.length];
        args[0] = "/create_room";
        args[1] = title.trim();
        for (int i = 0; i < selectedIndices.length; i++) {
            args[2 + i] = targetFriendIds.get(selectedIndices[i]);
        }

        creating = true;
        createBtn.setEnabled(false);

        if (!client.send(args)) {
            onCreateFailed();
        }
    }

    // 방 만들기 성공 응답(/ok /create_room)을 받으면 창 닫기
    public void onCreateSuccess() {
        creating = false;
        createBtn.setEnabled(true);
        setVisible(false);
    }

    // 방 만들기에 실패하면 다시 누를 수 있게 버튼 활성화
    public void onCreateFailed() {
        creating = false;
        createBtn.setEnabled(true);
    }
}

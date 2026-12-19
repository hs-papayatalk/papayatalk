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
import javax.swing.ListSelectionModel;

// 채팅방에 아직 들어와 있지 않은 친구를 골라 서버에 /invite를 보내는 팝업 창
public class InviteDialog extends JDialog {
    private final Client client;

    private final JLabel guideLabel = new JLabel("초대할 친구를 선택하세요");
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final ArrayList<String> friendIds = new ArrayList<>();
    private final JList<String> friendList = new JList<>(listModel);
    private final JButton inviteBtn = new JButton("초대");
    private final JButton addFriendBtn = new JButton("친구 추가");

    private String targetRoomId;
    private boolean inviting;

    public InviteDialog(Client client, JFrame owner) {
        super(owner, "친구 초대", false);
        this.client = client;

        setSize(320, 310);
        setResizable(false);
        setDefaultCloseOperation(JDialog.HIDE_ON_CLOSE);
        setLocationRelativeTo(owner);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                inviting = false;
                inviteBtn.setEnabled(true);
            }
        });

        JPanel panel = new JPanel();
        panel.setLayout(null);
        setContentPane(panel);

        guideLabel.setBounds(20, 15, 265, 24);
        panel.add(guideLabel);

        friendList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = new JScrollPane(friendList);
        scroll.setBounds(20, 45, 265, 165);
        panel.add(scroll);

        inviteBtn.setBounds(20, 225, 84, 32);
        inviteBtn.setFocusable(false);
        panel.add(inviteBtn);

        addFriendBtn.setBounds(110, 225, 92, 32);
        addFriendBtn.setFocusable(false);
        panel.add(addFriendBtn);

        JButton cancelBtn = new JButton("취소");
        cancelBtn.setBounds(208, 225, 77, 32);
        cancelBtn.setFocusable(false);
        panel.add(cancelBtn);

        inviteBtn.addActionListener(e -> submitInvite());
        addFriendBtn.addActionListener(e -> {
            inviting = false;
            setVisible(false);
            client.openUserSearch("");
        });
        cancelBtn.addActionListener(e -> {
            inviting = false;
            inviteBtn.setEnabled(!friendIds.isEmpty());
            setVisible(false);
        });
    }

    // 초대 가능한 친구 목록으로 창을 초기화하고 화면에 띄움
    public void open(String roomId, ArrayList<String> ids, ArrayList<String> labels, JFrame anchor) {
        this.targetRoomId = roomId;
        this.inviting = false;

        listModel.clear();
        friendIds.clear();

        for (int i = 0; i < ids.size(); i++) {
            friendIds.add(ids.get(i));
            listModel.addElement(labels.get(i));
        }

        friendList.clearSelection();
        boolean hasInvitable = !friendIds.isEmpty();
        if (hasInvitable) {
            guideLabel.setText("초대할 친구를 선택하세요");
        } else {
            guideLabel.setText("초대할 수 있는 친구가 없습니다.");
            listModel.addElement("모든 친구가 이미 참여 중이거나 친구가 없습니다.");
        }
        friendList.setEnabled(hasInvitable);
        inviteBtn.setEnabled(hasInvitable);

        setLocationRelativeTo(anchor);
        setVisible(true);
    }

    // 고른 친구 아이디로 서버에 /invite 전송
    private void submitInvite() {
        if (inviting || targetRoomId == null) {
            return;
        }

        int idx = friendList.getSelectedIndex();
        if (idx < 0 || idx >= friendIds.size()) {
            JOptionPane.showMessageDialog(this, "초대할 친구를 선택해 주세요.");
            return;
        }

        inviting = true;
        inviteBtn.setEnabled(false);

        if (!client.send("/invite", targetRoomId, friendIds.get(idx))) {
            onInviteFailed();
        }
    }

    public boolean isForRoom(String roomId) {
        return roomId != null && roomId.equals(targetRoomId);
    }

    // 초대 성공 응답(/ok /invite)을 받으면 창 닫기
    public void onInviteSuccess() {
        inviting = false;
        inviteBtn.setEnabled(true);
        setVisible(false);
    }

    // 초대 실패 시 버튼 다시 활성화
    public void onInviteFailed() {
        inviting = false;
        inviteBtn.setEnabled(true);
    }
}

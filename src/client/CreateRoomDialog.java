package client;

import java.util.ArrayList;
import java.util.Map;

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

public class CreateRoomDialog extends JDialog {
    CreateRoomDialog(Client client, JFrame owner) {
        super(owner, "채팅방 만들기", true);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setSize(280, 340);
        setLocationRelativeTo(owner);

        JPanel cPane = new JPanel();
        cPane.setLayout(null);
        setContentPane(cPane);

        JLabel titleLabel = new JLabel("방 제목");
        titleLabel.setBounds(20, 15, 60, 25);
        cPane.add(titleLabel);

        JTextField titleText = new JTextField();
        titleText.setBounds(80, 15, 165, 25);
        cPane.add(titleText);

        JLabel infoLabel = new JLabel("초대할 친구 (Ctrl 클릭으로 다중 선택)");
        infoLabel.setBounds(20, 50, 230, 20);
        cPane.add(infoLabel);

        DefaultListModel<String> model = new DefaultListModel<>();
        ArrayList<String> friendIds = new ArrayList<>();
        for (Map.Entry<String, String> entry : client.friendMap.entrySet()) {
            friendIds.add(entry.getKey());
            model.addElement(entry.getValue() + " (" + entry.getKey() + ")");
        }

        JList<String> list = new JList<>(model);
        list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBounds(20, 75, 225, 175);
        cPane.add(scroll);

        JButton createBtn = new JButton("만들기");
        createBtn.setBounds(20, 260, 225, 30);
        cPane.add(createBtn);

        createBtn.addActionListener(e -> {
            int[] selected = list.getSelectedIndices();
            if (selected.length == 0) {
                JOptionPane.showMessageDialog(this, "초대할 친구를 1명 이상 선택해 주세요.");
                return;
            }
            ArrayList<Object> args = new ArrayList<>();
            args.add("/create_room");
            args.add(titleText.getText().trim());
            for (int idx : selected) {
                args.add(friendIds.get(idx));
            }
            client.send(args.toArray());
            dispose();
        });
    }
}

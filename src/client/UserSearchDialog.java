package client;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class UserSearchDialog extends JDialog {
    private final Client client;

    private final JTextField idField = new JTextField();
    private final JButton searchButton = new JButton("검색");
    private final JLabel resultLabel =
            new JLabel("아이디를 입력하고 검색하세요.");
    private final JButton requestButton = new JButton("친구 요청");

    private String searchedId;
    private boolean searching;

    public UserSearchDialog(Client client, JFrame owner) {
        super(owner, "아이디로 친구 검색", false);
        this.client = client;

        setSize(380, 230);
        setResizable(false);
        setDefaultCloseOperation(JDialog.HIDE_ON_CLOSE);
        setLocationRelativeTo(owner);

        JPanel panel = new JPanel();
        panel.setLayout(null);
        setContentPane(panel);

        JLabel idLabel = new JLabel("아이디");
        idLabel.setBounds(20, 20, 60, 30);
        panel.add(idLabel);

        idField.setBounds(80, 20, 170, 30);
        panel.add(idField);

        searchButton.setBounds(260, 20, 80, 30);
        panel.add(searchButton);

        resultLabel.setBounds(20, 70, 330, 40);
        panel.add(resultLabel);

        requestButton.setBounds(20, 130, 320, 35);
        requestButton.setEnabled(false);
        panel.add(requestButton);

        searchButton.addActionListener(e -> search());
        idField.addActionListener(e -> search());

        requestButton.addActionListener(e -> {
            if (searchedId != null && !searching) {
                boolean sent =
                        client.send("/friend_req", searchedId);

                if (sent) {
                    setVisible(false);
                }
            }
        });
    }

    public void open(String initialId) {
        if (!searching) {
            idField.setText(initialId);
            idField.setEditable(true);
            searchButton.setEnabled(true);
            searchedId = null;
            resultLabel.setText("아이디를 확인하고 검색하세요.");
            requestButton.setText("친구 요청");
            requestButton.setEnabled(false);
        }

        setLocationRelativeTo(getOwner());
        setVisible(true);

        if (!searching) {
            idField.requestFocusInWindow();
        }
    }

    private void search() {
        if (searching) {
            return;
        }

        String id = idField.getText();
        searchedId = null;
        requestButton.setText("친구 요청");
        requestButton.setEnabled(false);
        resultLabel.setText("검색 결과가 없습니다.");

        if (id.trim().isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "검색할 아이디를 입력해 주세요.");
            return;
        }

        if (id.contains("\t")
                || id.contains("\r")
                || id.contains("\n")) {
            JOptionPane.showMessageDialog(
                    this,
                    "탭이나 줄바꿈은 입력할 수 없습니다.");
            return;
        }

        searching = true;
        searchButton.setEnabled(false);
        idField.setEditable(false);
        resultLabel.setText("검색 중입니다.");

        if (!client.send("/user_search", id)) {
            showError("검색 요청을 전송하지 못했습니다.");
        }
    }

    public void showResult(String id, String nickname) {
        searching = false;
        searchButton.setEnabled(true);
        idField.setEditable(true);

        searchedId = id;
        resultLabel.setText(nickname + " (" + id + ")");
        requestButton.setText(id + "님에게 친구 요청");
        requestButton.setEnabled(true);
    }

    public void showError(String reason) {
        searching = false;
        searchButton.setEnabled(true);
        idField.setEditable(true);

        searchedId = null;
        requestButton.setEnabled(false);
        requestButton.setText("친구 요청");
        resultLabel.setText(reason);
    }
}
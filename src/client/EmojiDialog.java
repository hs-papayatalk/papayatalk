package client;

import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

// 채팅방에서 보낼 기본 이모티콘(Twemoji 8종)을 고르는 팝업 창
public class EmojiDialog extends JDialog {
    private static final Color BG_COLOR = new Color(243, 248, 236);
    private static final Color BORDER_COLOR = new Color(202, 218, 184);

    public EmojiDialog(Client client, JFrame owner, String roomId) {
        super(owner, "이모티콘 선택", false);
        setSize(340, 210);
        setResizable(false);
        setDefaultCloseOperation(JDialog.HIDE_ON_CLOSE);
        setLocationRelativeTo(owner);

        JPanel grid = new JPanel(new GridLayout(2, 4, 8, 8));
        grid.setBackground(BG_COLOR);
        grid.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        for (int i = 0; i < MediaUtil.EMOJI_CODES.length; i++) {
            String code = MediaUtil.EMOJI_CODES[i];
            String label = MediaUtil.EMOJI_LABELS[i];
            ImageIcon icon = MediaUtil.getEmojiIcon(code, 42);

            JButton btn = new JButton(label, icon);
            btn.setVerticalTextPosition(SwingConstants.BOTTOM);
            btn.setHorizontalTextPosition(SwingConstants.CENTER);
            btn.setFont(btn.getFont().deriveFont(Font.PLAIN, 11f));
            btn.setFocusPainted(false);
            btn.setBackground(Color.WHITE);
            btn.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));

            btn.addActionListener(e -> {
                if (client.send("/chat", roomId, "emoji", code)) {
                    setVisible(false);
                }
            });

            grid.add(btn);
        }

        setContentPane(grid);
    }

    public void open(JFrame anchor) {
        setLocationRelativeTo(anchor);
        setVisible(true);
    }
}

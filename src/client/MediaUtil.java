package client;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import javax.swing.ImageIcon;

// 이모티콘 리소스 로드 및 채팅용 이미지 축소·Base64 변환을 담당하는 유틸 클래스
public class MediaUtil {
    // 서버 허용 상한선(1,500,000자)과 동일하게 맞춰 대용량 전송을 사전에 차단
    static final int MAX_IMAGE_DATA_LENGTH = 1_500_000;
    // 채팅방 전송 시 선명한 화질을 유지하면서 용량을 줄이기 위해 최대 800px로 제한
    private static final int SEND_MAX_SIDE = 800;
    private static final float JPEG_QUALITY = 0.88f;

    static final String[] EMOJI_CODES = {
        "emo_smile", "emo_joy", "emo_heart", "emo_thumbsup",
        "emo_cry", "emo_wow", "emo_angry", "emo_party"
    };

    static final String[] EMOJI_LABELS = {
        "웃음", "빵터짐", "하트", "최고",
        "눈물", "놀람", "화남", "축하"
    };

    private static final HashMap<String, ImageIcon> emojiCache = new HashMap<>();

    // 코드 이름에 해당하는 Twemoji PNG를 클래스패스에서 읽어 지정한 크기의 아이콘으로 반환
    static ImageIcon getEmojiIcon(String code, int size) {
        String key = code + "_" + size;
        ImageIcon cached = emojiCache.get(key);
        if (cached != null) {
            return cached;
        }

        URL url = MediaUtil.class.getResource("/client/emojis/" + code + ".png");
        if (url == null) {
            return null;
        }

        try {
            BufferedImage src = ImageIO.read(url);
            if (src == null) {
                return null;
            }
            ImageIcon icon = new ImageIcon(scaleImage(src, size, size, true));
            emojiCache.put(key, icon);
            return icon;
        } catch (IOException e) {
            return null;
        }
    }

    // 선택한 이미지 파일을 800px 이하 고화질 JPG(88%)로 변환한 뒤 Base64 문자열로 인코딩
    static String encodeImageFile(File file) throws IOException {
        BufferedImage src = ImageIO.read(file);
        if (src == null) {
            throw new IOException("지원하지 않는 이미지 파일입니다.");
        }

        int width = src.getWidth();
        int height = src.getHeight();
        int targetW = width;
        int targetH = height;

        if (width > SEND_MAX_SIDE || height > SEND_MAX_SIDE) {
            double scale = Math.min((double) SEND_MAX_SIDE / width, (double) SEND_MAX_SIDE / height);
            targetW = Math.max(1, (int) Math.round(width * scale));
            targetH = Math.max(1, (int) Math.round(height * scale));
        }

        // 투명 배경이 있는 PNG도 JPG 저장 시 검게 변하지 않도록 흰 배경 위에 그림
        BufferedImage rgb = scaleImage(src, targetW, targetH, false);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        writeJpeg(rgb, baos);

        String base64 = Base64.getEncoder().encodeToString(baos.toByteArray());
        if (base64.length() > MAX_IMAGE_DATA_LENGTH) {
            throw new IOException("이미지 용량이 너무 큽니다.");
        }

        return base64;
    }

    // 지정한 품질(JPEG_QUALITY)로 JPG 바이트 스트림 작성
    private static void writeJpeg(BufferedImage rgb, ByteArrayOutputStream baos) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        if (!writers.hasNext()) {
            if (!ImageIO.write(rgb, "jpg", baos)) {
                throw new IOException("이미지 변환에 실패했습니다.");
            }
            return;
        }

        ImageWriter writer = writers.next();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(JPEG_QUALITY);
            }
            writer.write(null, new IIOImage(rgb, null, null), param);
        } finally {
            writer.dispose();
        }
    }

    // 서버에서 받은 Base64 문자열을 BufferedImage로 복원
    static BufferedImage decodeImage(String base64) {
        try {
            byte[] bytes = Base64.getDecoder().decode(base64);
            return ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            return null;
        }
    }

    // 이미지를 비율 유지하며 지정한 최대 크기 안으로 맞춰 ImageIcon 생성
    static ImageIcon scaleToFit(BufferedImage src, int maxWidth, int maxHeight) {
        int width = src.getWidth();
        int height = src.getHeight();
        if (width <= maxWidth && height <= maxHeight) {
            return new ImageIcon(src);
        }

        double scale = Math.min((double) maxWidth / width, (double) maxHeight / height);
        int targetW = Math.max(1, (int) Math.round(width * scale));
        int targetH = Math.max(1, (int) Math.round(height * scale));
        return new ImageIcon(scaleImage(src, targetW, targetH, true));
    }

    // 고품질 보간으로 이미지 크기를 조절 (preserveAlpha=false면 흰 배경 JPG용 RGB로 변환)
    private static BufferedImage scaleImage(BufferedImage src, int width, int height, boolean preserveAlpha) {
        int imageType = preserveAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage out = new BufferedImage(width, height, imageType);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (!preserveAlpha) {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, width, height);
        }

        g.drawImage(src, 0, 0, width, height, null);
        g.dispose();
        return out;
    }
}

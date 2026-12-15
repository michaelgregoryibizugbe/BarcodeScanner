import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

public class MakeIcon {
    public static void main(String[] args) throws Exception {
        int[] sizes = {48, 72, 96, 144, 192};
        String[] dirs = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        for (int i = 0; i < sizes.length; i++) {
            int s = sizes[i];
            BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g.setColor(new Color(0x1B3A5C));
            g.fill(new RoundRectangle2D.Float(0, 0, s, s, s / 5f, s / 5f));

            g.setColor(new Color(0xF5A623));
            int mx = s / 5, top = s / 7, bot = s * 6 / 7;
            Polygon shield = new Polygon();
            shield.addPoint(s / 2, top);
            shield.addPoint(s - mx, s / 3);
            shield.addPoint(s - mx, s * 3 / 5);
            shield.addPoint(s / 2, bot);
            shield.addPoint(mx, s * 3 / 5);
            shield.addPoint(mx, s / 3);
            g.fillPolygon(shield);

            g.setColor(new Color(0x1B3A5C));
            g.setStroke(new BasicStroke(Math.max(2, s / 12f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int w = s / 4;
            int cx = s / 2, cy = s / 2;
            int[] xs = {cx - w / 2, cx - w / 8, cx + w / 2};
            int[] ys = {cy, cy + w / 3, cy - w / 2};
            for (int k = 0; k < 2; k++) {
                g.drawLine(xs[0], ys[0], xs[1], ys[1]);
                g.drawLine(xs[1], ys[1], xs[2], ys[2]);
            }

            g.dispose();
            File dir = new File("app/res/mipmap-" + dirs[i]);
            dir.mkdirs();
            ImageIO.write(img, "png", new File(dir, "ic_launcher.png"));
        }
        System.out.println("icons written");
    }
}

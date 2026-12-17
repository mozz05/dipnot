package dipnot;

import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/** Gerçek pencereyi açıp yalnızca pencere alanının görüntüsünü alır: java -cp out dipnot.SnapGui klasör */
public final class SnapGui {
    public static void main(String[] args) throws Exception {
        final File dir = new File(args[0]);
        dir.mkdirs();
        final Path data = Files.createTempFile("snapgui", ".json");
        Files.delete(data);
        final MainFrame[] f = new MainFrame[1];
        SwingUtilities.invokeAndWait(new Runnable() {
            public void run() {
                try {
                    Theme.install();
                    Store s = Store.open(data);
                    s.addDemoCourse();
                    s.setTeacherPassword("deneme-parola-1".toCharArray());
                    f[0] = new MainFrame(s);
                    f[0].setAlwaysOnTop(true);
                    f[0].setVisible(true);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        });
        Thread.sleep(1500);
        Robot r = new Robot();
        Rectangle b = f[0].getBounds();
        BufferedImage img = r.createScreenCapture(b);
        ImageIO.write(img, "png", new File(dir, "pencere-karsilama.png"));
        Files.deleteIfExists(data);
        System.exit(0);
    }
}

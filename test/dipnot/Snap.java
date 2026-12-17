package dipnot;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;

/** Ekran görüntüsü üretir (başsız): java -Djava.awt.headless=true -cp out dipnot.Snap klasör */
public final class Snap {
    static void layout(Component c) {
        c.doLayout();
        if (c instanceof Container) for (Component k : ((Container) c).getComponents()) layout(k);
    }

    static void png(JComponent c, int w, int h, File f) throws Exception {
        c.setSize(w, h);
        layout(c);
        layout(c);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        c.printAll(g);
        g.dispose();
        ImageIO.write(img, "png", f);
    }

    public static void main(String[] args) throws Exception {
        final File dir = new File(args[0]);
        dir.mkdirs();
        final Path data = Files.createTempFile("snap", ".json");
        Files.delete(data);
        SwingUtilities.invokeAndWait(new Runnable() {
            public void run() {
                try {
                    Theme.install();
                    Store s = Store.open(data);
                    Model.Course c = s.addDemoCourse();
                    s.loadDemoQuestions(c);

                    TeacherPanel tp = new TeacherPanel(s);
                    png(tp, 1100, 700, new File(dir, "hoca-ozet.png"));

                    StudentPanel sp = new StudentPanel(s);
                    sp.onShow();
                    png(sp, 1100, 700, new File(dir, "ogrenci-bos.png"));

                    java.util.List<Object[]> log = new java.util.ArrayList<Object[]>();
                    log.add(new Object[] {"q", "Yığın ile kuyruk arasındaki fark nedir?"});
                    log.add(new Object[] {"a", Answerer.answer(c, "Yığın ile kuyruk arasındaki fark nedir?")});
                    log.add(new Object[] {"q", "Ağaç veri yapısında dengeleme nasıl yapılır?"});
                    log.add(new Object[] {"a", Answerer.answer(c, "Ağaç veri yapısında dengeleme nasıl yapılır?")});
                    javax.swing.JEditorPane p = Theme.html();
                    p.setText(StudentPanel.html(c, log));
                    png(p, 1000, 640, new File(dir, "ogrenci-sohbet.png"));
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        });
        Files.deleteIfExists(data);
        System.out.println("tamam");
    }
}

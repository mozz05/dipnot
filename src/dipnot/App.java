package dipnot;

import java.io.IOException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Dipnot masaüstü sürümü. Çalıştırma: java -jar dipnot.jar  (isteğe bağlı: -Ddipnot.veri=/yol/veri.json) */
public final class App {
    private App() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            try {
                Store store = Store.open(Store.defaultFile());
                new MainFrame(store).setVisible(true);
            } catch (IOException | RuntimeException e) {
                JOptionPane.showMessageDialog(null, "Veri dosyası açılamadı:\n" + Store.defaultFile() + "\n\n" + e.getMessage(), "Dipnot", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}

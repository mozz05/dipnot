package dipnot;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.io.IOException;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JOptionPane;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;

/** Ana pencere: karşılama → (hoca parola kapısı → hoca paneli) | öğrenci paneli. */
final class MainFrame extends JFrame {
    private final Store store;
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final TeacherPanel teacher;
    private final StudentPanel student;
    private final Theme.Btn home = new Theme.Btn("← Başa dön", false);
    private final JPanel gate = new JPanel(new GridBagLayout());

    MainFrame(Store store) {
        super("Dipnot — Masaüstü");
        this.store = store;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(880, 600));
        setSize(1100, 740);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);

        teacher = new TeacherPanel(store);
        student = new StudentPanel(store);

        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.BG);
        bar.setBorder(javax.swing.BorderFactory.createCompoundBorder(
            javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE), Theme.padded(10, 16)));
        JLabel mark = new JLabel("<html><font color=\"#19d9c8\">dipnot</font><font color=\"#ececec\">.</font></html>");
        mark.setFont(Theme.font(22, Font.BOLD));
        bar.add(mark, BorderLayout.WEST);
        JPanel east = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        east.setBackground(Theme.BG);
        home.addActionListener(e -> showCard("karsilama"));
        east.add(home);
        bar.add(east, BorderLayout.EAST);

        root.setBackground(Theme.BG);
        root.add(welcome(), "karsilama");
        root.add(gate, "kapi");
        root.add(teacher, "hoca");
        root.add(student, "ogrenci");

        setLayout(new BorderLayout());
        add(bar, BorderLayout.NORTH);
        add(root, BorderLayout.CENTER);
        showCard("karsilama");
    }

    private void showCard(String name) {
        home.setVisible(!name.equals("karsilama"));
        cards.show(root, name);
        if (name.equals("hoca")) teacher.onShow();
        if (name.equals("ogrenci")) student.onShow();
    }

    private JPanel welcome() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Theme.BG);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.insets = new java.awt.Insets(6, 0, 6, 0);
        g.gridy = 0;
        p.add(Theme.label("Dijital eğitim asistanı", true), g);
        g.gridy = 1;
        JLabel h = new JLabel("Öğrenciler sorar. Notlar cevaplar.", SwingConstants.CENTER);
        h.setFont(Theme.font(36, Font.BOLD));
        h.setForeground(Theme.STRONG);
        p.add(h, g);
        g.gridy = 2;
        JLabel sub = new JLabel("<html><div style='text-align:center;width:520px'>Her cevabın altında bir dipnot var. Notlarda olmayan soruya “notlarda yok” denir ve hocana isimsiz iletilir.</div></html>", SwingConstants.CENTER);
        sub.setForeground(Theme.FG);
        sub.setFont(Theme.font(14, Font.PLAIN));
        p.add(sub, g);
        g.gridy = 3;
        g.insets = new java.awt.Insets(26, 0, 6, 0);
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        row.setBackground(Theme.BG);
        Theme.Btn st = new Theme.Btn("Öğrenciyim →", true);
        st.addActionListener(e -> showCard("ogrenci"));
        Theme.Btn te = new Theme.Btn("Hocayım →", false);
        te.addActionListener(e -> openTeacherGate());
        row.add(st);
        row.add(te);
        p.add(row, g);
        g.gridy = 4;
        g.insets = new java.awt.Insets(30, 0, 0, 0);
        JLabel foot = new JLabel("Veri bu bilgisayarda: " + Store.defaultFile(), SwingConstants.CENTER);
        foot.setForeground(new Color(0x70, 0x74, 0x78));
        foot.setFont(Theme.font(11, Font.PLAIN));
        p.add(foot, g);
        return p;
    }

    /** Hoca parolası: ilk açılışta belirlenir, sonra istenir. Parola yalnızca PBKDF2 özeti olarak saklanır. */
    private void openTeacherGate() {
        gate.removeAll();
        gate.setBackground(Theme.BG);
        final boolean first = !store.hasTeacherPassword();
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new java.awt.Insets(5, 0, 5, 0);
        int y = 0;
        g.gridy = y++;
        gate.add(Theme.label(first ? "İlk kurulum" : "Hoca girişi", true), g);
        g.gridy = y++;
        JLabel t = new JLabel(first ? "Hoca parolası belirle." : "Parolanı gir.");
        t.setFont(Theme.font(28, Font.BOLD));
        t.setForeground(Theme.STRONG);
        gate.add(t, g);
        final JPasswordField pw = new JPasswordField(24);
        final JPasswordField pw2 = new JPasswordField(24);
        Theme.field(pw);
        Theme.field(pw2);
        g.gridy = y++;
        gate.add(Theme.label(first ? "Parola (en az 8 karakter)" : "Parola", false), g);
        g.gridy = y++;
        gate.add(pw, g);
        if (first) {
            g.gridy = y++;
            gate.add(Theme.label("Parola (tekrar)", false), g);
            g.gridy = y++;
            gate.add(pw2, g);
        }
        final JLabel err = new JLabel(" ");
        err.setForeground(Theme.DANGER);
        g.gridy = y++;
        gate.add(err, g);
        Theme.Btn go = new Theme.Btn(first ? "Belirle ve gir →" : "Giriş yap →", true);
        java.awt.event.ActionListener act = e -> {
            try {
                if (first) {
                    if (!java.util.Arrays.equals(pw.getPassword(), pw2.getPassword())) {
                        err.setText("[HATA] Parolalar aynı değil.");
                        return;
                    }
                    store.setTeacherPassword(pw.getPassword());
                } else if (!store.verifyTeacher(pw.getPassword())) {
                    err.setText("[HATA] Parola yanlış.");
                    pw.setText("");
                    return;
                }
                pw.setText("");
                pw2.setText("");
                showCard("hoca");
            } catch (IllegalArgumentException ex) {
                err.setText("[HATA] " + ex.getMessage());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Kaydedilemedi: " + ex.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
            }
        };
        go.addActionListener(act);
        pw.addActionListener(first ? e -> pw2.requestFocusInWindow() : act);
        pw2.addActionListener(act);
        g.gridy = y;
        gate.add(go, g);
        gate.revalidate();
        gate.repaint();
        showCard("kapi");
        pw.requestFocusInWindow();
    }
}

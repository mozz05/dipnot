package dipnot;

import dipnot.Model.Course;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.IOException;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;

/** Hoca paneli: ders listesi + (Özet | Notlar | Sınıf) sekmeleri. */
final class TeacherPanel extends JPanel {
    private final Store store;
    private final DefaultListModel<Course> model = new DefaultListModel<Course>();
    private final JList<Course> list = new JList<Course>(model);
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final InsightsView insights;
    private final NotesView notes;
    private final ClassView cls;
    private final Theme.Btn[] tabs = new Theme.Btn[3];
    private final String[] names = {"ozet", "notlar", "sinif"};

    TeacherPanel(Store store) {
        super(new BorderLayout(0, 0));
        this.store = store;
        setBackground(Theme.BG);

        insights = new InsightsView(store);
        notes = new NotesView(store, this::afterEdit);
        cls = new ClassView(store, this::afterEdit);

        // sol: ders listesi
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFont(Theme.font(14, java.awt.Font.PLAIN));
        list.setBorder(Theme.padded(4, 6));
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) select(list.getSelectedValue());
        });
        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setBackground(Theme.BG);
        left.setBorder(Theme.padded(12, 14));
        left.setPreferredSize(new Dimension(250, 100));
        left.add(Theme.label("Derslerin", true), BorderLayout.NORTH);
        left.add(Theme.scroll(list), BorderLayout.CENTER);
        JPanel btns = new JPanel(new java.awt.GridLayout(0, 1, 0, 6));
        btns.setBackground(Theme.BG);
        Theme.Btn nw = new Theme.Btn("+ Yeni ders", true);
        nw.addActionListener(e -> newCourse());
        Theme.Btn demo = new Theme.Btn("Örnek ders ekle", false);
        demo.addActionListener(e -> addDemo());
        Theme.Btn del = new Theme.Btn("Dersi sil", false).danger();
        del.addActionListener(e -> deleteCourse());
        btns.add(nw);
        btns.add(demo);
        btns.add(del);
        left.add(btns, BorderLayout.SOUTH);
        add(left, BorderLayout.WEST);

        // sağ: sekmeler
        JPanel tabBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tabBar.setBackground(Theme.BG);
        tabBar.setBorder(Theme.padded(12, 14));
        String[] labels = {"Özet", "Notlar", "Sınıf"};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            tabs[i] = new Theme.Btn(labels[i], false);
            tabs[i].addActionListener(e -> showTab(k));
            tabBar.add(tabs[i]);
        }
        JLabel empty = new JLabel("Soldan bir ders seç ya da yeni ders aç.", SwingConstants.CENTER);
        empty.setForeground(Theme.FG);
        body.setBackground(Theme.BG);
        body.add(insights, names[0]);
        body.add(notes, names[1]);
        body.add(cls, names[2]);
        body.add(empty, "bos");
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(Theme.BG);
        right.add(tabBar, BorderLayout.NORTH);
        right.add(body, BorderLayout.CENTER);
        add(right, BorderLayout.CENTER);

        reload(null);
    }

    /** Panel her gösterildiğinde (öğrenci tarafında değişen veriler için) tazelenir. */
    void onShow() {
        Course keep = list.getSelectedValue();
        reload(keep);
    }

    private void reload(Course keep) {
        model.clear();
        for (Course c : store.courses()) model.addElement(c);
        if (keep != null && model.contains(keep)) list.setSelectedValue(keep, true);
        else if (!model.isEmpty()) list.setSelectedIndex(0);
        else select(null);
    }

    private void select(Course c) {
        insights.show(c);
        notes.show(c);
        cls.show(c);
        if (c == null) {
            cards.show(body, "bos");
            for (Theme.Btn t : tabs) t.setEnabled(false);
        } else {
            for (Theme.Btn t : tabs) t.setEnabled(true);
            showTab(0);
        }
    }

    private void showTab(int k) {
        for (int i = 0; i < 3; i++) tabs[i].setSolid(i == k);
        cards.show(body, names[k]);
        if (k == 0) insights.refresh();
    }

    private void afterEdit() {
        list.repaint();
        insights.refresh();
    }

    private void newCourse() {
        String t = JOptionPane.showInputDialog(this, "Ders adı:", "Yeni ders", JOptionPane.PLAIN_MESSAGE);
        if (t == null) return;
        try {
            Course c = store.addCourse(t);
            reload(c);
        } catch (IOException ex) {
            error(ex);
        }
    }

    private void addDemo() {
        try {
            reload(store.addDemoCourse());
        } catch (IOException ex) {
            error(ex);
        }
    }

    private void deleteCourse() {
        Course c = list.getSelectedValue();
        if (c == null) return;
        if (JOptionPane.showConfirmDialog(this, "“" + c.title + "” dersi, notları ve tüm soruları silinsin mi? Geri alınamaz.", "Dersi sil", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            store.removeCourse(c);
            reload(null);
        } catch (IOException ex) {
            error(ex);
        }
    }

    private void error(IOException ex) {
        JOptionPane.showMessageDialog(this, "İşlem yapılamadı: " + ex.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
    }
}

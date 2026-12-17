package dipnot;

import dipnot.Model.Course;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.io.IOException;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/** Ders ayarları: ad, anlatım yönergesi, sınıf mevcudu; demo soruları. */
final class ClassView extends JPanel {
    private final Store store;
    private final Runnable onChanged;
    private final JTextField title = new JTextField();
    private final JTextArea instruction = new JTextArea(5, 30);
    private final JSpinner enrolled = new JSpinner(new SpinnerNumberModel(30, 1, 5000, 1));
    private Course course;

    ClassView(Store store, Runnable onChanged) {
        super(new GridBagLayout());
        this.store = store;
        this.onChanged = onChanged;
        setBackground(Theme.BG);
        setBorder(Theme.padded(12, 14));
        Theme.field(title);
        Theme.field(instruction);
        instruction.setLineWrap(true);
        instruction.setWrapStyleWord(true);
        ((JSpinner.DefaultEditor) enrolled.getEditor()).getTextField().setBackground(Theme.PANEL);
        ((JSpinner.DefaultEditor) enrolled.getEditor()).getTextField().setForeground(Theme.STRONG);
        enrolled.setBorder(Theme.line());

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new java.awt.Insets(0, 0, 6, 0);
        int y = 0;
        g.gridy = y++;
        add(Theme.label("Ders adı", false), g);
        g.gridy = y++;
        add(title, g);
        g.gridy = y++;
        g.insets = new java.awt.Insets(10, 0, 6, 0);
        add(Theme.label("Anlatım yönergesi (öğrenciye gösterilir)", false), g);
        g.insets = new java.awt.Insets(0, 0, 6, 0);
        g.gridy = y++;
        add(Theme.scroll(instruction), g);
        g.gridy = y++;
        g.insets = new java.awt.Insets(10, 0, 6, 0);
        add(Theme.label("Sınıf mevcudu (Struggle Score ölçeği)", false), g);
        g.insets = new java.awt.Insets(0, 0, 6, 0);
        g.gridy = y++;
        g.fill = GridBagConstraints.NONE;
        g.anchor = GridBagConstraints.WEST;
        add(enrolled, g);

        JPanel acts = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        acts.setBackground(Theme.BG);
        Theme.Btn save = new Theme.Btn("Kaydet", true);
        save.addActionListener(e -> save());
        Theme.Btn demo = new Theme.Btn("Demo öğrenci sorularını yükle", false);
        demo.addActionListener(e -> run(true));
        Theme.Btn clear = new Theme.Btn("Soruları temizle", false).danger();
        clear.addActionListener(e -> run(false));
        acts.add(save);
        acts.add(demo);
        acts.add(clear);
        g.gridy = y++;
        g.insets = new java.awt.Insets(14, 0, 0, 0);
        g.fill = GridBagConstraints.HORIZONTAL;
        add(acts, g);

        g.gridy = y;
        g.weighty = 1;
        g.fill = GridBagConstraints.BOTH;
        JPanel filler = new JPanel();
        filler.setBackground(Theme.BG);
        add(filler, g);
    }

    void show(Course c) {
        this.course = c;
        title.setText(c == null ? "" : c.title);
        instruction.setText(c == null ? "" : c.instruction);
        enrolled.setValue(c == null ? 30 : Math.max(1, c.enrolled));
    }

    private void save() {
        if (course == null) return;
        String t = title.getText().trim();
        course.title = t.isEmpty() ? course.title : t;
        course.instruction = instruction.getText();
        course.enrolled = ((Number) enrolled.getValue()).intValue();
        persist();
    }

    private void run(boolean load) {
        if (course == null) return;
        if (!load && JOptionPane.showConfirmDialog(this, "Bu dersin tüm öğrenci soruları ve verdiğin onaylar silinsin mi?", "Soruları temizle", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            if (load) store.loadDemoQuestions(course);
            else store.clearQuestions(course);
            onChanged.run();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Kaydedilemedi: " + ex.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void persist() {
        try {
            store.save();
            onChanged.run();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Kaydedilemedi: " + ex.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }
}

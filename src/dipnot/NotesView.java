package dipnot;

import dipnot.Model.Course;
import dipnot.Model.Note;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import javax.swing.DefaultListModel;
import javax.swing.JFileChooser;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

/** Ders notları: bölümler "## Başlık" satırlarıyla ayrılır; cevaplar bu bölümlerden alıntılanır. */
final class NotesView extends JPanel {
    private final Store store;
    private final Runnable onChanged;
    private final DefaultListModel<Note> model = new DefaultListModel<Note>();
    private final JList<Note> list = new JList<Note>(model);
    private final JTextField title = new JTextField();
    private final JTextArea text = new JTextArea();
    private Course course;
    private Note current;
    private boolean loading;

    NotesView(Store store, Runnable onChanged) {
        super(new BorderLayout(12, 0));
        this.store = store;
        this.onChanged = onChanged;
        setBackground(Theme.BG);
        setBorder(Theme.padded(12, 14));

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFont(Theme.font(14, java.awt.Font.PLAIN));
        list.setBorder(Theme.padded(4, 6));
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) select(list.getSelectedValue());
        });
        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setBackground(Theme.BG);
        left.add(Theme.label("Notlar", true), BorderLayout.NORTH);
        left.add(Theme.scroll(list), BorderLayout.CENTER);
        JPanel leftBtns = new JPanel(new java.awt.GridLayout(0, 1, 0, 6));
        leftBtns.setBackground(Theme.BG);
        Theme.Btn add = new Theme.Btn("+ Not ekle", false);
        add.addActionListener(e -> addNote());
        Theme.Btn imp = new Theme.Btn("Dosyadan ekle (.txt/.md)", false);
        imp.addActionListener(e -> importFile());
        Theme.Btn del = new Theme.Btn("Notu sil", false).danger();
        del.addActionListener(e -> deleteNote());
        leftBtns.add(add);
        leftBtns.add(imp);
        leftBtns.add(del);
        left.add(leftBtns, BorderLayout.SOUTH);
        left.setPreferredSize(new Dimension(230, 100));

        Theme.field(title);
        Theme.field(text);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(Theme.BG);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new java.awt.Insets(0, 0, 6, 0);
        g.gridy = 0;
        right.add(Theme.label("Not başlığı", false), g);
        g.gridy = 1;
        right.add(title, g);
        g.gridy = 2;
        right.add(Theme.label("Metin — bölümleri “## Başlık” ile ayır", false), g);
        g.gridy = 3;
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1;
        right.add(Theme.scroll(text), g);
        g.gridy = 4;
        g.weighty = 0;
        g.fill = GridBagConstraints.NONE;
        g.anchor = GridBagConstraints.EAST;
        g.insets = new java.awt.Insets(8, 0, 0, 0);
        JPanel acts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        acts.setBackground(Theme.BG);
        Theme.Btn save = new Theme.Btn("Kaydet", true);
        save.addActionListener(e -> save());
        acts.add(save);
        right.add(acts, g);

        add(left, BorderLayout.WEST);
        add(right, BorderLayout.CENTER);
        setEnabledAll(false);
    }

    private void setEnabledAll(boolean on) {
        title.setEnabled(on);
        text.setEnabled(on);
    }

    void show(Course c) {
        commit();
        this.course = c;
        this.current = null;
        loading = true;
        model.clear();
        if (c != null) for (Note n : c.notes) model.addElement(n);
        loading = false;
        title.setText("");
        text.setText("");
        setEnabledAll(false);
        if (c != null && !c.notes.isEmpty()) list.setSelectedIndex(0);
    }

    /** Alanlardaki değişiklikleri mevcut nota yazar (henüz diske değil). */
    private void commit() {
        if (current == null || loading) return;
        current.title = title.getText().trim().isEmpty() ? "Adsız not" : title.getText().trim();
        current.text = text.getText();
    }

    private void select(Note n) {
        if (loading) return;
        commit();
        current = n;
        loading = true;
        title.setText(n == null ? "" : n.title);
        text.setText(n == null ? "" : n.text);
        text.setCaretPosition(0);
        loading = false;
        setEnabledAll(n != null);
        list.repaint();
    }

    private void addNote() {
        if (course == null) return;
        commit();
        Note n = new Note(Store.newNoteId(), "Yeni not", "## Bölüm\nBuraya notu yaz.");
        course.notes.add(n);
        model.addElement(n);
        list.setSelectedValue(n, true);
    }

    private void deleteNote() {
        if (course == null || current == null) return;
        if (JOptionPane.showConfirmDialog(this, "“" + current.title + "” notu silinsin mi?", "Notu sil", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        Note gone = current;
        current = null;
        course.notes.remove(gone);
        model.removeElement(gone);
        title.setText("");
        text.setText("");
        setEnabledAll(false);
        persist();
    }

    private void importFile() {
        if (course == null) return;
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Metin dosyaları (.txt, .md)", "txt", "md"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        try {
            if (f.length() > 2_000_000) throw new IOException("Dosya 2 MB'tan büyük.");
            String body = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            if (body.indexOf('�') >= 0) throw new IOException("Dosya UTF-8 değil; UTF-8 olarak kaydedip yeniden dene.");
            commit();
            String name = f.getName().replaceAll("\\.[^.]+$", "");
            Note n = new Note(Store.newNoteId(), name, body.trim().isEmpty() ? "" : (body.contains("## ") ? body : "## " + name + "\n" + body));
            course.notes.add(n);
            model.addElement(n);
            list.setSelectedValue(n, true);
            persist();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Aktarılamadı: " + ex.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void save() {
        commit();
        persist();
        list.repaint();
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

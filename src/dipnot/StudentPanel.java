package dipnot;

import dipnot.Model.Answer;
import dipnot.Model.Course;
import dipnot.Model.Note;
import dipnot.Model.Source;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JSplitPane;
import javax.swing.ListSelectionModel;
import javax.swing.JComboBox;
import javax.swing.JEditorPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.HyperlinkEvent;

/** Öğrenci: ders seç, soru sor, kaynaklı cevap al. Ad hiçbir yere yazılmaz; soru takma kodla saklanır. */
final class StudentPanel extends JPanel {
    private final Store store;
    private final JComboBox<Course> courseBox = new JComboBox<Course>();
    private final JTextField name = new JTextField(14);
    private final JTextField input = new JTextField();
    private final JEditorPane chat = Theme.html();
    private final List<Object[]> log = new ArrayList<Object[]>(); // {"q", metin} | {"a", Answer} | {"e", hata}
    private final DefaultListModel<Note> noteModel = new DefaultListModel<Note>();
    private final JList<Note> noteList = new JList<Note>(noteModel);
    private final JEditorPane noteView = Theme.html();
    private final JCheckBox onlyNote = new JCheckBox("Yalnız seçili notta ara");
    private boolean switching;

    StudentPanel(Store store) {
        super(new BorderLayout(0, 0));
        this.store = store;
        setBackground(Theme.BG);

        Theme.field(name);
        Theme.field(input);
        courseBox.setFont(Theme.font(14, java.awt.Font.PLAIN));
        courseBox.addActionListener(e -> {
            if (!switching) {
                log.clear();
                refreshNotes();
                render();
            }
        });

        JPanel top = new JPanel(new GridBagLayout());
        top.setBackground(Theme.BG);
        top.setBorder(Theme.padded(12, 14));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new java.awt.Insets(0, 0, 4, 12);
        g.anchor = GridBagConstraints.WEST;
        g.gridy = 0;
        g.gridx = 0;
        top.add(Theme.label("Ders", true), g);
        g.gridx = 1;
        top.add(Theme.label("Adın (kaydedilmez, yalnızca takma kod üretilir)", false), g);
        g.gridy = 1;
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        top.add(courseBox, g);
        g.gridx = 1;
        g.weightx = 0;
        top.add(name, g);
        add(top, BorderLayout.NORTH);

        chat.addHyperlinkListener(e -> {
            if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED && e.getDescription().startsWith("sor:")) ask(e.getDescription().substring(4));
        });

        // Sol: hocanın yüklediği notlar (öğrenci okuyabilir). Sağ: soru-cevap.
        noteList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        noteList.setFont(Theme.font(14, java.awt.Font.PLAIN));
        noteList.setBorder(Theme.padded(4, 6));
        noteList.setVisibleRowCount(5);
        noteList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showNote(noteList.getSelectedValue());
        });
        noteView.addHyperlinkListener(e -> {
            if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED && e.getDescription().startsWith("sor:")) ask(e.getDescription().substring(4));
        });
        onlyNote.setOpaque(false);
        onlyNote.setForeground(Theme.FG);
        onlyNote.setFont(Theme.font(12, java.awt.Font.PLAIN));
        JPanel notesTop = new JPanel(new BorderLayout(0, 6));
        notesTop.setBackground(Theme.BG);
        notesTop.add(Theme.label("Hocanın notları", true), BorderLayout.NORTH);
        notesTop.add(Theme.scroll(noteList), BorderLayout.CENTER);
        notesTop.add(onlyNote, BorderLayout.SOUTH);
        JPanel notesPanel = new JPanel(new BorderLayout(0, 8));
        notesPanel.setBackground(Theme.BG);
        notesPanel.setBorder(Theme.padded(0, 14));
        notesPanel.add(notesTop, BorderLayout.NORTH);
        notesPanel.add(Theme.scroll(noteView), BorderLayout.CENTER);
        notesPanel.setPreferredSize(new java.awt.Dimension(380, 100));

        JPanel chatPanel = new JPanel(new BorderLayout(0, 0));
        chatPanel.setBackground(Theme.BG);
        chatPanel.add(Theme.scroll(chat), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(8, 0));
        bottom.setBackground(Theme.BG);
        bottom.setBorder(Theme.padded(12, 14));
        Theme.Btn send = new Theme.Btn("Sor →", true);
        send.addActionListener(e -> ask(input.getText()));
        input.addActionListener(e -> ask(input.getText()));
        bottom.add(input, BorderLayout.CENTER);
        bottom.add(send, BorderLayout.EAST);
        chatPanel.add(bottom, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, notesPanel, chatPanel);
        split.setBorder(null);
        split.setResizeWeight(0.4);
        split.setDividerSize(6);
        split.setBackground(Theme.BG);
        add(split, BorderLayout.CENTER);
        refreshNotes();
        render();
    }

    /** Seçili dersin notlarını listeye yükler. */
    private void refreshNotes() {
        Course c = (Course) courseBox.getSelectedItem();
        Note keep = noteList.getSelectedValue();
        noteModel.clear();
        if (c != null) for (Note n : c.notes) noteModel.addElement(n);
        if (noteModel.isEmpty()) {
            showNote(null);
            return;
        }
        int idx = 0;
        if (keep != null) {
            for (int i = 0; i < noteModel.size(); i++) if (noteModel.get(i).id != null && noteModel.get(i).id.equals(keep.id)) idx = i;
        }
        noteList.setSelectedIndex(idx);
        showNote(noteModel.get(idx));
    }

    private void showNote(Note n) {
        noteView.setText(noteHtml(n));
        SwingUtilities.invokeLater(() -> noteView.setCaretPosition(0));
    }

    /** Notu okunur HTML'e çevirir: "## Başlık" bölümleri başlık olur, her bölümün altında "Bu bölümü sor" bağlantısı vardır. */
    static String noteHtml(Note n) {
        StringBuilder h = new StringBuilder("<html><body bgcolor=\"#040507\" text=\"#bfbfbf\">");
        if (n == null) {
            return h.append("<p><font size=\"2\">Bu derse henüz not eklenmemiş. Hocan not yükleyince burada okuyabilirsin.</font></p></body></html>").toString();
        }
        h.append("<h2>").append(Theme.esc(n.title == null ? "" : n.title)).append("</h2>");
        String[] lines = (n.text == null ? "" : n.text).replace("\r", "").split("\n");
        StringBuilder para = new StringBuilder();
        String openSection = null;
        for (String raw : lines) {
            String line = raw.trim();
            boolean sec = line.startsWith("##");
            boolean top = !sec && line.startsWith("#");
            if (sec || top || line.isEmpty()) {
                if (para.length() > 0) {
                    h.append("<p>").append(para).append("</p>");
                    para.setLength(0);
                }
            }
            if (sec || top) {
                if (openSection != null) h.append(askLink(openSection));
                String t = line.replaceFirst("^#+\\s*", "");
                h.append(sec ? "<h3><font color=\"#ececec\">" : "<h2>").append(Theme.esc(t)).append(sec ? "</font></h3>" : "</h2>");
                openSection = sec ? t : null;
            } else if (!line.isEmpty()) {
                if (para.length() > 0) para.append("<br>");
                para.append(Theme.esc(line.startsWith("- ") || line.startsWith("* ") ? "• " + line.substring(2) : line));
            }
        }
        if (para.length() > 0) h.append("<p>").append(para).append("</p>");
        if (openSection != null) h.append(askLink(openSection));
        return h.append("</body></html>").toString();
    }

    private static String askLink(String section) {
        String q = section.toLowerCase().endsWith("nedir") ? section + "?" : section + " nedir?";
        return "<p><font size=\"2\"><a href=\"sor:" + Theme.esc(q) + "\">↳ Bu bölümü sor</a></font></p>";
    }

    void onShow() {
        Course keep = (Course) courseBox.getSelectedItem();
        switching = true;
        DefaultComboBoxModel<Course> m = new DefaultComboBoxModel<Course>();
        for (Course c : store.courses()) m.addElement(c);
        courseBox.setModel(m);
        if (keep != null && store.courses().contains(keep)) courseBox.setSelectedItem(keep);
        switching = false;
        refreshNotes();
        render();
    }

    private void ask(String raw) {
        String q = raw == null ? "" : raw.trim();
        Course c = (Course) courseBox.getSelectedItem();
        if (q.isEmpty()) return;
        if (c == null) {
            fail("Önce bir ders gerek. Hocan notları ekleyince burada görünür.");
            return;
        }
        if (name.getText().trim().isEmpty()) {
            fail("Önce adını yaz (kaydedilmez; yalnızca aynı kişinin sorularını isimsiz birleştirmek için takma kod üretilir).");
            name.requestFocusInWindow();
            return;
        }
        if (q.length() > 500) q = q.substring(0, 500);
        Course target = c;
        Note sel = noteList.getSelectedValue();
        if (onlyNote.isSelected() && sel != null) {
            target = new Course(c.id, c.title);
            target.instruction = c.instruction;
            target.notes.add(sel);
        }
        Answer a = Answerer.answer(target, q);
        try {
            store.addQuestion(c, name.getText(), q, a);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Soru kaydedilemedi: " + ex.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        }
        log.add(new Object[] {"q", q});
        log.add(new Object[] {"a", a});
        input.setText("");
        render();
    }

    private void fail(String msg) {
        log.add(new Object[] {"e", msg});
        render();
    }

    void render() {
        chat.setText(html((Course) courseBox.getSelectedItem(), log));
        SwingUtilities.invokeLater(() -> chat.setCaretPosition(chat.getDocument().getLength()));
    }

    private static final Pattern SECTION = Pattern.compile("^##\\s+(.+)$", Pattern.MULTILINE);

    /** Test edilebilsin diye saf işlev. */
    static String html(Course c, List<Object[]> log) {
        StringBuilder h = new StringBuilder("<html><body bgcolor=\"#040507\" text=\"#bfbfbf\">");
        if (c == null) {
            h.append("<h1>Anlamadığını sor.</h1><p>Henüz ders yok. Hocan bir ders açıp not ekleyince burada seçebilirsin.</p>");
            return h.append("</body></html>").toString();
        }
        if (log.isEmpty()) {
            h.append("<h1>Anlamadığını sor.</h1><p><font size=\"2\">[SINIFTA SORMAYA ÇEKİNDİĞİN ŞEYİ BURAYA YAZ]</font></p>");
            if (!c.instruction.trim().isEmpty())
                h.append("<p><font size=\"2\">[HOCANIN YÖNERGESİ]</font><br>").append(Theme.esc(c.instruction)).append("</p>");
            int n = 0;
            StringBuilder chips = new StringBuilder();
            for (dipnot.Model.Note note : c.notes) {
                Matcher m = SECTION.matcher(note.text);
                while (m.find() && n < 3) {
                    String s = m.group(1).trim();
                    String q = s.toLowerCase().endsWith("nedir") ? s + "?" : s + " nedir?";
                    chips.append("<a href=\"sor:").append(Theme.esc(q)).append("\">").append(Theme.esc(q)).append("</a> &nbsp;&nbsp; ");
                    n++;
                }
            }
            if (n > 0) h.append("<p>").append(chips).append("</p>");
            h.append("<p><font size=\"2\">Soldaki notları okuyabilirsin. Cevaplar yalnızca hocanın notlarından gelir. Sorun, adın olmadan takma bir kodla kaydedilir.</font></p>");
        }
        for (Object[] e : log) {
            String kind = (String) e[0];
            if (kind.equals("q")) {
                h.append("<table width=\"100%\"><tr><td align=\"right\"><font color=\"#ececec\" size=\"4\"><b>").append(Theme.esc((String) e[1])).append("</b></font></td></tr></table>");
            } else if (kind.equals("e")) {
                h.append("<p><font color=\"#ff7a6b\">[HATA] ").append(Theme.esc((String) e[1])).append("</font></p>");
            } else {
                Answer a = (Answer) e[1];
                if (a.inScope) {
                    h.append("<p><font color=\"#19d9c8\" size=\"2\">[CEVAP · ").append(Theme.esc(a.topicLabel == null ? "" : a.topicLabel).toUpperCase()).append("]</font><br>")
                        .append("<font color=\"#ececec\" size=\"4\">").append(Theme.esc(a.text)).append("</font></p>");
                    for (Source s : a.sources)
                        h.append("<p><font size=\"2\"><b>[").append(s.n).append("]</b> ").append(Theme.esc(s.note)).append(" › ").append(Theme.esc(s.section))
                            .append("<br>").append(Theme.esc(s.excerpt)).append("</font></p>");
                } else {
                    h.append("<p><font color=\"#19d9c8\" size=\"2\">[NOTLARDA YOK]</font><br>").append(Theme.esc(a.text)).append("</p>");
                }
                h.append("<hr color=\"#3a3d40\">");
            }
        }
        return h.append("</body></html>").toString();
    }
}

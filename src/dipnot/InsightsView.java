package dipnot;

import dipnot.Model.Course;
import java.awt.BorderLayout;
import java.io.IOException;
import javax.swing.JEditorPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.event.HyperlinkEvent;

/** Hoca özeti: zorlanılan konular (Struggle Score), öneriler (onay hocada), notlarda olmayan sorular. */
final class InsightsView extends JPanel {
    private final Store store;
    private final JEditorPane pane = Theme.html();
    private Course course;

    InsightsView(Store store) {
        super(new BorderLayout());
        this.store = store;
        setBackground(Theme.BG);
        add(Theme.scroll(pane), BorderLayout.CENTER);
        pane.addHyperlinkListener(e -> {
            if (e.getEventType() != HyperlinkEvent.EventType.ACTIVATED || course == null) return;
            String d = e.getDescription();
            int i = d.indexOf(':');
            if (i < 0) return;
            String act = d.substring(0, i), key = d.substring(i + 1);
            try {
                store.setApproval(course, key, "onay".equals(act) ? "approved" : "yoksay".equals(act) ? "dismissed" : "pending");
                refresh();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Kaydedilemedi: " + ex.getMessage());
            }
        });
    }

    void show(Course c) {
        this.course = c;
        refresh();
    }

    void refresh() {
        if (course == null) {
            pane.setText("<html><body bgcolor=\"#040507\"></body></html>");
            return;
        }
        pane.setText(html(course, Insights.compute(course)));
        SwingUtilities.invokeLater(() -> pane.setCaretPosition(0));
    }

    private static String stat(String label, String value) {
        return "<td><font color=\"#bfbfbf\" size=\"2\">[" + label + "]</font><br><font color=\"#19d9c8\" size=\"6\">" + value + "</font></td>";
    }

    private static String bar(int score) {
        int w = 160, a = Math.max(0, Math.min(w, (int) Math.round(score * w / 100.0)));
        StringBuilder sb = new StringBuilder("<table cellspacing=\"0\" cellpadding=\"0\" width=\"" + w + "\"><tr>");
        if (a > 0) sb.append("<td width=\"").append(a).append("\" height=\"5\" bgcolor=\"#19d9c8\"></td>");
        if (a < w) sb.append("<td width=\"").append(w - a).append("\" height=\"5\" bgcolor=\"#3a3d40\"></td>");
        return sb.append("</tr></table>").toString();
    }

    /** Test edilebilsin diye saf işlev. */
    static String html(Course course, Insights in) {
        StringBuilder h = new StringBuilder("<html><body bgcolor=\"#040507\" text=\"#bfbfbf\">");
        h.append("<font color=\"#bfbfbf\" size=\"2\">[HOCA PANOSU]</font>");
        h.append("<h1>").append(Theme.esc(course.title)).append("</h1>");
        long pending = 0;
        for (Insights.Recommendation r : in.recommendations) if (r.status.equals("pending")) pending++;
        h.append("<table cellpadding=\"8\"><tr>")
            .append(stat("SORU", String.valueOf(in.questions)))
            .append(stat("ÖĞRENCİ", String.valueOf(in.students)))
            .append(stat("NOTLARDA KARŞILIĞI", in.questions == 0 ? "—" : "%" + Math.round(in.inScopeRate * 100)))
            .append(stat("BEKLEYEN ÖNERİ", String.valueOf(pending)))
            .append("</tr></table>");

        h.append("<h2>[01] Zorlanılan konular</h2>");
        if (in.topics.isEmpty()) {
            h.append("<p>Henüz soru yok. Öğrenciler sordukça konular burada Struggle Score ile sıralanır.</p>");
        }
        int rank = 1;
        for (Insights.Topic t : in.topics) {
            h.append("<table width=\"100%\" cellpadding=\"6\"><tr><td width=\"30\"><font size=\"2\">")
                .append(String.format("%02d", rank++)).append("</font></td><td><font color=\"#ececec\" size=\"4\">")
                .append(Theme.esc(t.label)).append("</font><br><font size=\"2\">").append(Theme.esc(t.note)).append(" · ")
                .append(t.students).append(" öğrenci · ").append(t.asks).append(" soru</font>");
            if (!t.examples.isEmpty()) h.append("<br><i><font size=\"2\">“").append(Theme.esc(t.examples.get(t.examples.size() - 1))).append("”</font></i>");
            h.append("</td><td width=\"170\">").append(bar(t.score)).append("</td><td width=\"50\" align=\"right\"><font color=\"#19d9c8\" size=\"5\">")
                .append(t.score).append("</font></td></tr></table>");
        }

        h.append("<h2>[02] Sonraki ders için öneriler</h2>");
        h.append("<font size=\"2\">Hiçbir öneri sen onaylamadan uygulanmış sayılmaz.</font>");
        if (in.recommendations.isEmpty()) {
            h.append("<p>Öneri üretmek için yeterli sinyal yok (Struggle Score 25 ve üzeri gerekir).</p>");
        }
        for (Insights.Recommendation r : in.recommendations) {
            String state = r.status.equals("approved") ? "<font color=\"#19d9c8\">[ONAYLANDI]</font>" : r.status.equals("dismissed") ? "[YOKSAYILDI]" : "[BEKLİYOR]";
            h.append("<p>").append(state).append(" ").append(Theme.esc(r.text)).append("<br>");
            if (r.status.equals("pending"))
                h.append("<a href=\"onay:").append(Theme.esc(r.key)).append("\">Onayla</a> &nbsp; <a href=\"yoksay:").append(Theme.esc(r.key)).append("\">Yoksay</a>");
            else h.append("<a href=\"geri:").append(Theme.esc(r.key)).append("\">Geri al</a>");
            h.append("</p>");
        }

        h.append("<h2>[03] Notlarında olmayan sorular</h2>");
        if (in.uncovered.isEmpty()) h.append("<p>Notlarda karşılığı olmayan soru yok.</p>");
        for (Insights.Uncovered u : in.uncovered) {
            h.append("<p><font color=\"#19d9c8\" size=\"4\">×").append(u.count).append("</font> &nbsp; ").append(Theme.esc(u.examples.get(0)))
                .append("<br><font size=\"2\">").append(u.students).append(" öğrenci · notlara eklemeyi düşün</font></p>");
        }
        return h.append("</body></html>").toString();
    }
}

package dipnot;

import dipnot.Model.Answer;
import dipnot.Model.Course;
import dipnot.Model.Note;
import dipnot.Model.Question;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Tek dosyalık JSON deposu (varsayılan: ~/.dipnot-masaustu/veri.json). Hoca parolası PBKDF2 ile özetlenir.
 * Öğrenci adı hiçbir yere yazılmaz; sorular ders başına takma kodla (SHA-256) saklanır.
 */
public final class Store {
    private final Path file;
    private final List<Course> courses = new ArrayList<Course>();
    private String teacherSalt = "";
    private String teacherHash = "";

    private Store(Path file) {
        this.file = file;
    }

    public static Path defaultFile() {
        String override = System.getProperty("dipnot.veri");
        if (override != null && !override.isEmpty()) return Paths.get(override);
        return Paths.get(System.getProperty("user.home"), ".dipnot-masaustu", "veri.json");
    }

    public static Store open(Path file) throws IOException {
        Store s = new Store(file);
        if (Files.exists(file)) s.read(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
        return s;
    }

    public List<Course> courses() {
        return courses;
    }

    // ---- ders işlemleri ----

    public Course addCourse(String title) throws IOException {
        Course c = new Course(UUID.randomUUID().toString(), title.trim().isEmpty() ? "Yeni ders" : title.trim());
        courses.add(c);
        save();
        return c;
    }

    public Course addDemoCourse() throws IOException {
        Course c = Seed.demoCourse(UUID.randomUUID().toString());
        courses.add(c);
        save();
        return c;
    }

    public void removeCourse(Course c) throws IOException {
        courses.remove(c);
        save();
    }

    public static String newNoteId() {
        return "not-" + Long.toString(System.currentTimeMillis(), 36) + "-" + Integer.toString(new SecureRandom().nextInt(1296), 36);
    }

    // ---- sorular ----

    /** Ders başına takma kod: öğrenci adı + ders kimliğinin SHA-256 özetinin ilk 10 karakteri. */
    public static String pseudonym(String courseId, String studentName) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest((courseId + ":" + studentName.trim().toLowerCase()).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.substring(0, 10);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public void addQuestion(Course c, String studentName, String text, Answer a) throws IOException {
        c.questions.add(new Question(pseudonym(c.id, studentName), text, System.currentTimeMillis(), a.topic, a.confidence, a.inScope));
        save();
    }

    public void loadDemoQuestions(Course c) throws IOException {
        long t = System.currentTimeMillis();
        for (String[] q : Seed.DEMO_QUESTIONS) {
            Answer a = Answerer.answer(c, q[1]);
            c.questions.add(new Question(q[0], q[1], t++, a.topic, a.confidence, a.inScope));
        }
        save();
    }

    public void clearQuestions(Course c) throws IOException {
        c.questions.clear();
        c.approvals.clear();
        save();
    }

    public void setApproval(Course c, String key, String status) throws IOException {
        if ("pending".equals(status)) c.approvals.remove(key);
        else c.approvals.put(key, status);
        save();
    }

    // ---- hoca parolası ----

    public boolean hasTeacherPassword() {
        return !teacherHash.isEmpty();
    }

    public void setTeacherPassword(char[] pw) throws IOException {
        if (pw.length < 8) throw new IllegalArgumentException("Parola en az 8 karakter olmalı.");
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        teacherSalt = hex(salt);
        teacherHash = hex(pbkdf2(pw, salt));
        save();
    }

    public boolean verifyTeacher(char[] pw) {
        if (!hasTeacherPassword()) return false;
        byte[] want = unhex(teacherHash);
        byte[] got = pbkdf2(pw, unhex(teacherSalt));
        return MessageDigest.isEqual(want, got); // sabit zamanlı karşılaştırma
    }

    private static byte[] pbkdf2(char[] pw, byte[] salt) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(pw, salt, 120_000, 256)).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    private static byte[] unhex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return b;
    }

    // ---- kalıcılık ----

    public synchronized void save() throws IOException {
        Map<String, Object> root = new LinkedHashMap<String, Object>();
        root.put("surum", 1.0);
        root.put("hocaTuz", teacherSalt);
        root.put("hocaOzet", teacherHash);
        List<Object> cs = new ArrayList<Object>();
        for (Course c : courses) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", c.id);
            m.put("baslik", c.title);
            m.put("yonerge", c.instruction);
            m.put("mevcut", (double) c.enrolled);
            List<Object> ns = new ArrayList<Object>();
            for (Note n : c.notes) {
                Map<String, Object> nm = new LinkedHashMap<String, Object>();
                nm.put("id", n.id);
                nm.put("baslik", n.title);
                nm.put("metin", n.text);
                ns.add(nm);
            }
            m.put("notlar", ns);
            List<Object> qs = new ArrayList<Object>();
            for (Question q : c.questions) {
                Map<String, Object> qm = new LinkedHashMap<String, Object>();
                qm.put("sid", q.sid);
                qm.put("metin", q.text);
                qm.put("zaman", (double) q.ts);
                qm.put("konu", q.topic);
                qm.put("guven", q.confidence);
                qm.put("kapsamda", q.inScope);
                qs.add(qm);
            }
            m.put("sorular", qs);
            m.put("onaylar", new LinkedHashMap<String, Object>(c.approvals));
            cs.add(m);
        }
        root.put("dersler", cs);
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(tmp, Json.write(root).getBytes(StandardCharsets.UTF_8));
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    @SuppressWarnings("unchecked")
    private void read(String json) {
        Map<String, Object> root = (Map<String, Object>) Json.parse(json);
        teacherSalt = str(root.get("hocaTuz"));
        teacherHash = str(root.get("hocaOzet"));
        Object cl = root.get("dersler");
        if (!(cl instanceof List)) return;
        for (Object o : (List<Object>) cl) {
            Map<String, Object> m = (Map<String, Object>) o;
            Course c = new Course(str(m.get("id")), str(m.get("baslik")));
            c.instruction = str(m.get("yonerge"));
            if (m.get("mevcut") instanceof Number) c.enrolled = ((Number) m.get("mevcut")).intValue();
            if (m.get("notlar") instanceof List)
                for (Object no : (List<Object>) m.get("notlar")) {
                    Map<String, Object> nm = (Map<String, Object>) no;
                    c.notes.add(new Note(str(nm.get("id")), str(nm.get("baslik")), str(nm.get("metin"))));
                }
            if (m.get("sorular") instanceof List)
                for (Object qo : (List<Object>) m.get("sorular")) {
                    Map<String, Object> qm = (Map<String, Object>) qo;
                    c.questions.add(new Question(str(qm.get("sid")), str(qm.get("metin")),
                        qm.get("zaman") instanceof Number ? ((Number) qm.get("zaman")).longValue() : 0L,
                        qm.get("konu") == null ? null : str(qm.get("konu")),
                        qm.get("guven") instanceof Number ? ((Number) qm.get("guven")).doubleValue() : 0,
                        Boolean.TRUE.equals(qm.get("kapsamda"))));
                }
            if (m.get("onaylar") instanceof Map)
                for (Map.Entry<String, Object> e : ((Map<String, Object>) m.get("onaylar")).entrySet()) c.approvals.put(e.getKey(), str(e.getValue()));
            courses.add(c);
        }
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }
}

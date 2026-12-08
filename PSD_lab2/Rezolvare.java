import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;

/**
 * Lucrarea de laborator nr. 2 - Varianta 3
 * Tema: Gruparea firelor de executie. Modificarea prioritatii.
 *
 * Structura variantei 3:
 * Main{ GN{ GH{Tha(4), Thb(3), Thc(6), Thd(3)}, ThA(3) },
 *       GM{ Th1(2), Th2(3), Th3(3) },
 *       Th1(8), Th2(3) }
 *
 * Fisierul contine:
 *  - Rezolvare        : crearea grupurilor si firelor, nivelul mediu si avansat, enumerarea
 *  - FirAvansat       : fir cu metoda run() suprascrisa (nivelul avansat)
 *  - FereastraPrincipala : interfata grafica (Swing)
 */
public class Rezolvare {

    /** Descrierea unui fir din tabel: grupa in care intra, numele si prioritatea. */
    private static class DescriereFir {
        final String grupa;
        final String nume;
        final int prioritate;

        DescriereFir(String grupa, String nume, int prioritate) {
            this.grupa = grupa;
            this.nume = nume;
            this.prioritate = prioritate;
        }
    }

    /** Firele variantei 3, exact ca in tabelul 1. */
    private static final DescriereFir[] FIRE_VARIANTA_3 = {
            new DescriereFir("GH", "Tha", 4),
            new DescriereFir("GH", "Thb", 3),
            new DescriereFir("GH", "Thc", 6),
            new DescriereFir("GH", "Thd", 3),
            new DescriereFir("GN", "ThA", 3),
            new DescriereFir("GM", "Th1", 2),
            new DescriereFir("GM", "Th2", 3),
            new DescriereFir("GM", "Th3", 3),
            new DescriereFir("Main", "Th1", 8),
            new DescriereFir("Main", "Th2", 3),
    };

    private final Consumer<String> log;      // unde se scrie textul (consola sau fereastra)
    private ThreadGroup main, gn, gh, gm;
    private final List<Thread> fire = new ArrayList<>();

    // Firele nu se termina pana nu le enumeram, altfel nu ar mai fi "active"
    // si enumerate() nu le-ar mai gasi.
    private CountDownLatch eliberare;
    private CountDownLatch auAfisat;

    public Rezolvare(Consumer<String> log) {
        this.log = log;
    }

    // ------------------------------------------------------------------
    // Crearea structurii de grupuri
    // ------------------------------------------------------------------

    /** Creeaza ierarhia de grupuri: Main -> GN -> GH si Main -> GM. */
    private void creeazaGrupurile() {
        main = new ThreadGroup("Main");
        gn = new ThreadGroup(main, "GN");
        gh = new ThreadGroup(gn, "GH");
        gm = new ThreadGroup(main, "GM");
        fire.clear();
        eliberare = new CountDownLatch(1);
        auAfisat = new CountDownLatch(FIRE_VARIANTA_3.length);
    }

    private ThreadGroup grupaDupaNume(String nume) {
        switch (nume) {
            case "GN": return gn;
            case "GH": return gh;
            case "GM": return gm;
            default:   return main;
        }
    }

    /** Firul asteapta pana cand programul ii permite sa se termine. */
    private void asteaptaEliberarea() {
        try {
            eliberare.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ------------------------------------------------------------------
    // Nivelul MEDIU: NU se suprascrie run() din clasa Thread
    // ------------------------------------------------------------------

    public void nivelMediu() throws InterruptedException {
        log.accept("================ NIVELUL MEDIU ================");
        log.accept("(firele sunt obiecte Thread simple, run() NU este suprascrisa)");
        creeazaGrupurile();

        for (DescriereFir d : FIRE_VARIANTA_3) {
            // Constructorul Thread(ThreadGroup, Runnable, String):
            // sarcina se da printr-un Runnable, clasa Thread ramane neschimbata.
            Thread t = new Thread(grupaDupaNume(d.grupa), this::asteaptaEliberarea, d.nume);
            t.setPriority(d.prioritate);
            fire.add(t);
        }
        for (Thread t : fire) {
            t.start();
        }

        enumera();
        termina();
    }

    // ------------------------------------------------------------------
    // Nivelul AVANSAT: se suprascrie run() din clasa Thread
    // ------------------------------------------------------------------

    /** Fir propriu: in run() afiseaza numele sau si grupa din care face parte. */
    private class FirAvansat extends Thread {
        FirAvansat(ThreadGroup grupa, String nume, int prioritate) {
            super(grupa, nume);
            setPriority(prioritate);
        }

        @Override
        public void run() {
            log.accept("Salut de la firul " + getName()
                    + " | grupa: " + getThreadGroup().getName()
                    + " | prioritate: " + getPriority());
            auAfisat.countDown();
            asteaptaEliberarea();
        }
    }

    public void nivelAvansat() throws InterruptedException {
        log.accept("================ NIVELUL AVANSAT ================");
        log.accept("(clasa FirAvansat extinde Thread si suprascrie run())");
        creeazaGrupurile();

        for (DescriereFir d : FIRE_VARIANTA_3) {
            fire.add(new FirAvansat(grupaDupaNume(d.grupa), d.nume, d.prioritate));
        }

        log.accept("--- Mesajele afisate de fire din run() ---");
        for (Thread t : fire) {
            t.start();
        }
        auAfisat.await(); // asteptam ca toate firele sa-si afiseze mesajul

        log.accept("");
        log.accept("--- Prioritatile extrase cu getPriority() ---");
        for (Thread t : fire) {
            log.accept(String.format("%-4s (grupa %-4s) -> prioritate %d",
                    t.getName(), t.getThreadGroup().getName(), t.getPriority()));
        }

        enumera();
        termina();
    }

    // ------------------------------------------------------------------
    // Enumerarea firelor din grupa Main si din subgrupe
    // ------------------------------------------------------------------

    private void enumera() {
        log.accept("");
        log.accept("--- Enumerarea firelor din grupa Main si subgrupele ei ---");
        log.accept("Fire active in Main (cu subgrupe): " + main.activeCount()
                + ", subgrupe: " + main.activeGroupCount());
        enumeraGrupa(main, 0);
    }

    /** Afiseaza firele direct din grupa, apoi coboara recursiv in subgrupe. */
    private void enumeraGrupa(ThreadGroup grupa, int nivel) {
        String indent = "    ".repeat(nivel);
        log.accept(indent + "Grupa: " + grupa.getName()
                + " (parinte: " + grupa.getParent().getName()
                + ", maxPriority=" + grupa.getMaxPriority() + ")");

        Thread[] threads = new Thread[grupa.activeCount() + 1];
        int n = grupa.enumerate(threads, false); // false = doar firele din aceasta grupa
        for (int i = 0; i < n; i++) {
            Thread t = threads[i];
            log.accept(indent + "    Fir: " + t.getName()
                    + " | grupa: " + t.getThreadGroup().getName()
                    + " | prioritate: " + t.getPriority());
        }

        ThreadGroup[] subgrupe = new ThreadGroup[grupa.activeGroupCount() + 1];
        int m = grupa.enumerate(subgrupe, false);
        for (int i = 0; i < m; i++) {
            enumeraGrupa(subgrupe[i], nivel + 1);
        }
    }

    /** Elibereaza firele si asteapta sa se termine. */
    private void termina() throws InterruptedException {
        eliberare.countDown();
        for (Thread t : fire) {
            t.join();
        }
        log.accept("");
        log.accept("Toate cele " + fire.size() + " fire s-au terminat.");
        log.accept("");
    }

    // ------------------------------------------------------------------
    // Arborele structurii (pentru interfata grafica)
    // ------------------------------------------------------------------

    /** Deschide interfata grafica. */
    public static void deschideFereastra() {
        SwingUtilities.invokeLater(() -> new FereastraPrincipala().setVisible(true));
    }

    public static DefaultMutableTreeNode arboreStructura() {
        DefaultMutableTreeNode rMain = new DefaultMutableTreeNode("Grupa Main");
        DefaultMutableTreeNode rGN = new DefaultMutableTreeNode("Grupa GN");
        DefaultMutableTreeNode rGH = new DefaultMutableTreeNode("Grupa GH");
        DefaultMutableTreeNode rGM = new DefaultMutableTreeNode("Grupa GM");
        rMain.add(rGN);
        rGN.add(rGH);
        rMain.add(rGM);

        for (DescriereFir d : FIRE_VARIANTA_3) {
            DefaultMutableTreeNode nod =
                    new DefaultMutableTreeNode(d.nume + " (prioritate " + d.prioritate + ")");
            switch (d.grupa) {
                case "GH": rGH.add(nod); break;
                case "GN": rGN.add(nod); break;
                case "GM": rGM.add(nod); break;
                default:   rMain.add(nod);
            }
        }
        return rMain;
    }
}

/** Interfata grafica a programului. */
class FereastraPrincipala extends JFrame {

    private static final long serialVersionUID = 1L;

    private final JTextArea zonaText = new JTextArea();
    private final JButton btnMediu = new JButton("Nivel mediu");
    private final JButton btnAvansat = new JButton("Nivel avansat");
    private final JButton btnCurata = new JButton("Curata");

    FereastraPrincipala() {
        super("Lab 2 - Gruparea firelor de executie (Varianta 3)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(950, 600);
        setLocationRelativeTo(null);

        // Stanga: arborele structurii
        JTree arbore = new JTree(new DefaultTreeModel(Rezolvare.arboreStructura()));
        for (int i = 0; i < arbore.getRowCount(); i++) {
            arbore.expandRow(i);
        }
        JScrollPane panouArbore = new JScrollPane(arbore);
        panouArbore.setBorder(BorderFactory.createTitledBorder("Structura variantei 3"));
        panouArbore.setPreferredSize(new Dimension(280, 0));

        // Dreapta: rezultatele
        zonaText.setEditable(false);
        zonaText.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JScrollPane panouText = new JScrollPane(zonaText);
        panouText.setBorder(BorderFactory.createTitledBorder("Rezultatul executiei"));

        // Sus: butoanele
        JPanel panouButoane = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panouButoane.add(btnMediu);
        panouButoane.add(btnAvansat);
        panouButoane.add(btnCurata);
        panouButoane.add(new JLabel("  Main{GN{GH{Tha(4), Thb(3), Thc(6), Thd(3)}, ThA(3)}, "
                + "GM{Th1(2), Th2(3), Th3(3)}, Th1(8), Th2(3)}"));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, panouArbore, panouText);
        add(panouButoane, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);

        btnMediu.addActionListener(e -> executa(true));
        btnAvansat.addActionListener(e -> executa(false));
        btnCurata.addActionListener(e -> zonaText.setText(""));
    }

    /** Scrie un rand in fereastra (si in consola). Poate fi apelat din orice fir. */
    private void scrie(String text) {
        System.out.println(text);
        SwingUtilities.invokeLater(() -> {
            zonaText.append(text + "\n");
            zonaText.setCaretPosition(zonaText.getDocument().getLength());
        });
    }

    /** Ruleaza nivelul ales intr-un fir separat, ca fereastra sa nu se blocheze. */
    private void executa(boolean mediu) {
        setButoane(false);
        new Thread(() -> {
            try {
                Rezolvare r = new Rezolvare(this::scrie);
                if (mediu) {
                    r.nivelMediu();
                } else {
                    r.nivelAvansat();
                }
            } catch (InterruptedException ex) {
                scrie("Executia a fost intrerupta.");
            } finally {
                SwingUtilities.invokeLater(() -> setButoane(true));
            }
        }, "Executor").start();
    }

    private void setButoane(boolean activ) {
        btnMediu.setEnabled(activ);
        btnAvansat.setEnabled(activ);
    }
}

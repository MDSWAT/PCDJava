import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.text.DefaultCaret;
import java.awt.*;

/*
 * Lucrarea de laborator nr. 3 - PCD, varianta 3
 * Punctul de intrare + interfata grafica (Swing).
 * Logica firelor de executie se afla in Rezolvare.java.
 *
 * Compilare:  javac Main.java Rezolvare.java
 * Rulare:     java Main            (interfata grafica)
 *             java Main -consola   (afisare in consola)
 */
public class Main {

    private static JTextField tfNume, tfPrenume, tfGrupa, tfDisciplina;
    private static JTextArea taTablou, taFinal;
    private static final JTextArea[] taFire = new JTextArea[5]; // indicii 1..4
    private static JButton btnStart;
    private static JLabel lblStare;

    public static void main(String[] args) {
        boolean consola = args.length > 0 && args[0].equals("-consola");
        if (consola || GraphicsEnvironment.isHeadless()) {
            ruleazaInConsola();
        } else {
            SwingUtilities.invokeLater(Main::creeazaFereastra);
        }
    }

    // ------------------------------------------------------------- consola

    private static void ruleazaInConsola() {
        Rezolvare.Afisare out = (zona, text) -> {
            synchronized (System.out) {
                if (zona == Rezolvare.FINAL || zona == Rezolvare.TABLOU) {
                    System.out.print(text);
                } else {
                    System.out.print("[Th" + zona + "] " + text);
                }
                System.out.flush();
            }
        };
        Rezolvare r = new Rezolvare("Numele", "Prenumele", "Grupa",
                "Programarea concurenta si distribuita", out);
        r.porneste();
        try {
            r.asteaptaTerminarea();
        } catch (InterruptedException ignored) {
        }
        System.out.println("Toate firele s-au terminat.");
    }

    // ---------------------------------------------------------- interfata

    private static void creeazaFereastra() {
        JFrame f = new JFrame("Lab 3 PCD - Sincronizarea firelor (varianta 3)");
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setLayout(new BorderLayout(6, 6));

        // date student + buton
        JPanel sus = new JPanel(new GridBagLayout());
        sus.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));
        tfNume = new JTextField("Numele", 12);
        tfPrenume = new JTextField("Prenumele", 12);
        tfGrupa = new JTextField("Grupa", 8);
        tfDisciplina = new JTextField("Programarea concurenta si distribuita", 26);
        btnStart = new JButton("Start");
        lblStare = new JLabel("Introduceti datele si apasati Start");

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 4, 2, 4);
        c.anchor = GridBagConstraints.WEST;
        adauga(sus, c, 0, "Nume:", tfNume);
        adauga(sus, c, 2, "Prenume:", tfPrenume);
        adauga(sus, c, 4, "Grupa:", tfGrupa);
        c.gridy = 1; c.gridx = 0;
        sus.add(new JLabel("Disciplina:"), c);
        c.gridx = 1; c.gridwidth = 3; c.fill = GridBagConstraints.HORIZONTAL;
        sus.add(tfDisciplina, c);
        c.gridx = 4; c.gridwidth = 1; c.fill = GridBagConstraints.NONE;
        sus.add(btnStart, c);
        c.gridx = 5;
        sus.add(lblStare, c);

        // tabloul generat
        taTablou = zona(4);
        JScrollPane spTablou = cuTitlu(taTablou, "Tabloul generat si numerele impare");

        // cele 4 fire
        String[] titluri = {
                "",
                "Th1 - sume impare 2 cate 2 (de la primul element)",
                "Th2 - sume impare 2 cate 2 (de la ultimul element)",
                "Th3 - interval [0, 798] de la inceput",
                "Th4 - interval [1456, 2111] de la sfarsit"
        };
        JPanel grila = new JPanel(new GridLayout(2, 2, 6, 6));
        for (int i = 1; i <= 4; i++) {
            taFire[i] = zona(10);
            grila.add(cuTitlu(taFire[i], titluri[i]));
        }

        // mesajele finale
        taFinal = zona(4);
        taFinal.setFont(new Font(Font.MONOSPACED, Font.BOLD, 16));
        JScrollPane spFinal = cuTitlu(taFinal, "Mesaje finale (litera cu litera, 100 ms)");

        JPanel centru = new JPanel(new BorderLayout(6, 6));
        centru.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
        centru.add(spTablou, BorderLayout.NORTH);
        centru.add(grila, BorderLayout.CENTER);
        centru.add(spFinal, BorderLayout.SOUTH);

        f.add(sus, BorderLayout.NORTH);
        f.add(centru, BorderLayout.CENTER);

        btnStart.addActionListener(e -> pornesteFirele());

        f.setSize(1100, 780);
        f.setLocationRelativeTo(null);
        f.setVisible(true);
    }

    private static void pornesteFirele() {
        taTablou.setText("");
        taFinal.setText("");
        for (int i = 1; i <= 4; i++) taFire[i].setText("");
        btnStart.setEnabled(false);
        lblStare.setText("Firele ruleaza...");

        // fiecare text trimis de un fir este adaugat in zona lui, pe firul Swing
        Rezolvare.Afisare out = (zona, text) -> SwingUtilities.invokeLater(() -> {
            JTextArea ta = zona == Rezolvare.TABLOU ? taTablou
                    : zona == Rezolvare.FINAL ? taFinal
                    : taFire[zona];
            ta.append(text);
        });

        Rezolvare r = new Rezolvare(tfNume.getText(), tfPrenume.getText(),
                tfGrupa.getText(), tfDisciplina.getText(), out);
        r.porneste();

        // fir separat care asteapta (join) terminarea celor 4 fire,
        // ca interfata sa nu se blocheze
        new Thread(() -> {
            try {
                r.asteaptaTerminarea();
            } catch (InterruptedException ignored) {
            }
            SwingUtilities.invokeLater(() -> {
                lblStare.setText("Toate firele s-au terminat");
                btnStart.setEnabled(true);
            });
        }, "Observator").start();
    }

    // ------------------------------------------------------------ ajutatoare

    private static void adauga(JPanel p, GridBagConstraints c, int x, String eticheta, JComponent comp) {
        c.gridy = 0;
        c.gridx = x;
        p.add(new JLabel(eticheta), c);
        c.gridx = x + 1;
        p.add(comp, c);
    }

    private static JTextArea zona(int randuri) {
        JTextArea ta = new JTextArea(randuri, 30);
        ta.setEditable(false);
        ta.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        ((DefaultCaret) ta.getCaret()).setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);
        return ta;
    }

    private static JScrollPane cuTitlu(JTextArea ta, String titlu) {
        JScrollPane sp = new JScrollPane(ta);
        sp.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), titlu, TitledBorder.LEFT, TitledBorder.TOP));
        return sp;
    }
}

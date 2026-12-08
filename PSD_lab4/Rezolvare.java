import java.util.Random;

/*
 * Lucrarea de laborator nr. 3 - PCD
 * Sincronizarea firelor de executie prin metodele clasei Thread.
 *
 * Varianta 3:
 *   Th1 - sumele numerelor impare doua cate doua, incepand cu primul element
 *   Th2 - sumele numerelor impare doua cate doua, incepand cu ultimul element
 *   Th3 - parcurge de la inceput intervalul [0, 798]
 *   Th4 - parcurge de la sfarsit intervalul [1456, 2111]
 *
 * Dupa ce TOATE sarcinile s-au terminat, mesajele apar in ordinea:
 *   Th2 -> Numele, Th4 -> Grupa, Th1 -> Prenumele, Th3 -> Disciplina
 *   (fiecare litera la un interval de 100 ms)
 *
 * Metode de sincronizare folosite (cate 2 diferite pentru fiecare membru):
 *   Membrul 1 (Th1, Th2): join()    - Th1 asteapta terminarea lui Th4
 *                         interrupt() - Th1 il "trezeste" pe Th3 cand a terminat
 *   Membrul 2 (Th3, Th4): isAlive() - Th4 asteapta cat timp Th2 este viu
 *                         sleep()   - Th3 "doarme" pana este intrerupt de Th1;
 *                                     Th2 asteapta cu sleep() terminarea sarcinilor
 */
public class Rezolvare {

    /** Canalul prin care firele isi trimit rezultatele catre interfata. */
    public interface Afisare {
        void scrie(int zona, String text);
    }

    // zonele de afisare
    public static final int TABLOU = 0;  // tabloul generat
    public static final int FINAL = 5;   // mesajele finale (litera cu litera)
    // zonele 1..4 corespund firelor Th1..Th4

    private static final int MARIME = 100;
    private static final int PAUZA_LITERA = 100;   // ms intre litere
    private static final int PAUZA_PERECHE = 100;  // ms intre sumele Th1/Th2
    private static final int PAUZA_NUMAR = 5;      // ms intre numerele Th3/Th4

    private final String nume, prenume, grupa, disciplina;
    private final Afisare out;

    private final int[] tablou = new int[MARIME];
    private int[] impare;

    // indicatori: sarcina firului i s-a terminat (volatile => vizibili intre fire)
    private volatile boolean gata1, gata2, gata3, gata4;

    private Th1 th1;
    private Th2 th2;
    private Th3 th3;
    private Th4 th4;

    public Rezolvare(String nume, String prenume, String grupa, String disciplina, Afisare out) {
        this.nume = nume;
        this.prenume = prenume;
        this.grupa = grupa;
        this.disciplina = disciplina;
        this.out = out;
    }

    /** Genereaza tabloul, extrage numerele impare si porneste cele 4 fire. */
    public void porneste() {
        genereazaDate();

        th1 = new Th1();
        th2 = new Th2();
        th3 = new Th3();
        th4 = new Th4();

        th1.setName("Th1");
        th2.setName("Th2");
        th3.setName("Th3");
        th4.setName("Th4");

        th1.start();
        th2.start();
        th3.start();
        th4.start();
    }

    /** Asteapta (cu join) terminarea completa a tuturor firelor. */
    public void asteaptaTerminarea() throws InterruptedException {
        th1.join();
        th2.join();
        th3.join();
        th4.join();
    }

    // ------------------------------------------------------------------ date

    private void genereazaDate() {
        Random rnd = new Random();
        StringBuilder sb = new StringBuilder("Tabloul generat (" + MARIME + " elemente):\n");
        int nrImpare = 0;
        for (int i = 0; i < MARIME; i++) {
            tablou[i] = rnd.nextInt(101) + 15;           // valori in [15, 115]
            if (tablou[i] % 2 != 0) nrImpare++;
            sb.append(tablou[i]).append(i % 25 == 24 ? "\n" : " ");
        }
        impare = new int[nrImpare];
        int k = 0;
        for (int v : tablou) {
            if (v % 2 != 0) impare[k++] = v;
        }
        sb.append("Numere impare (").append(nrImpare).append("): ");
        for (int v : impare) sb.append(v).append(' ');
        sb.append('\n');
        out.scrie(TABLOU, sb.toString());
    }

    // --------------------------------------------------------------- utilitare

    private static void pauza(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // pastram semnalul de intrerupere
        }
    }

    /** Afiseaza textul litera cu litera, la interval de 100 ms. */
    private void afiseazaLent(String text) {
        for (int i = 0; i < text.length(); i++) {
            out.scrie(FINAL, String.valueOf(text.charAt(i)));
            pauza(PAUZA_LITERA);
        }
        out.scrie(FINAL, "\n");
    }

    // ------------------------------------------------------------------- Th1

    /** Sumele numerelor impare doua cate doua, de la primul element. */
    private class Th1 extends Thread {
        @Override
        public void run() {
            out.scrie(1, "Starting Thread 1\n");
            for (int i = 0; i + 1 < impare.length; i += 2) {
                int s = impare[i] + impare[i + 1];
                out.scrie(1, impare[i] + " + " + impare[i + 1] + " = " + s + "\n");
                pauza(PAUZA_PERECHE);
            }
            if (impare.length % 2 != 0) {
                out.scrie(1, "(ultimul element " + impare[impare.length - 1] + " ramane fara pereche)\n");
            }
            gata1 = true;
            out.scrie(1, "Th1: sarcina terminata\n");

            // SINCRONIZARE 1 (join): Th1 asteapta pana Th4 a afisat grupa
            try {
                th4.join();
            } catch (InterruptedException e) {
                return;
            }
            afiseazaLent("Th1 - Prenumele: " + prenume);

            // SINCRONIZARE 2 (interrupt): Th1 il trezeste pe Th3
            th3.interrupt();
        }
    }

    // ------------------------------------------------------------------- Th2

    /** Sumele numerelor impare doua cate doua, de la ultimul element. */
    private class Th2 extends Thread {
        @Override
        public void run() {
            out.scrie(2, "Starting Thread 2\n");
            for (int i = impare.length - 1; i - 1 >= 0; i -= 2) {
                int s = impare[i] + impare[i - 1];
                out.scrie(2, impare[i] + " + " + impare[i - 1] + " = " + s + "\n");
                pauza(PAUZA_PERECHE);
            }
            if (impare.length % 2 != 0) {
                out.scrie(2, "(primul element " + impare[0] + " ramane fara pereche)\n");
            }
            gata2 = true;
            out.scrie(2, "Th2: sarcina terminata\n");

            // Th2 incepe afisarea doar cand TOATE sarcinile s-au terminat
            while (!(gata1 && gata2 && gata3 && gata4)) {
                pauza(20);
            }
            afiseazaLent("Th2 - Numele: " + nume);
            // la iesirea din run() Th2 nu mai este "alive" -> Th4 poate continua
        }
    }

    // ------------------------------------------------------------------- Th3

    /** Parcurge de la inceput intervalul [0, 798]. */
    private class Th3 extends Thread {
        @Override
        public void run() {
            out.scrie(3, "Starting Thread 3\n");
            StringBuilder linie = new StringBuilder();
            int cnt = 0;
            for (int i = 0; i <= 798; i++) {
                linie.append(i).append(' ');
                if (++cnt == 10 || i == 798) {
                    out.scrie(3, linie.append('\n').toString());
                    linie.setLength(0);
                    cnt = 0;
                }
                pauza(PAUZA_NUMAR);
            }
            gata3 = true;
            out.scrie(3, "Th3: sarcina terminata\n");

            // SINCRONIZARE (sleep + intrerupere): Th3 "doarme" pana cand Th1
            // il intrerupe dupa ce a afisat prenumele
            try {
                Thread.sleep(Long.MAX_VALUE);
            } catch (InterruptedException e) {
                // semnalul de la Th1 - a venit randul lui Th3
            }
            afiseazaLent("Th3 - Disciplina: " + disciplina);
        }
    }

    // ------------------------------------------------------------------- Th4

    /** Parcurge de la sfarsit intervalul [1456, 2111]. */
    private class Th4 extends Thread {
        @Override
        public void run() {
            out.scrie(4, "Starting Thread 4\n");
            StringBuilder linie = new StringBuilder();
            int cnt = 0;
            for (int i = 2111; i >= 1456; i--) {
                linie.append(i).append(' ');
                if (++cnt == 10 || i == 1456) {
                    out.scrie(4, linie.append('\n').toString());
                    linie.setLength(0);
                    cnt = 0;
                }
                pauza(PAUZA_NUMAR);
            }
            gata4 = true;
            out.scrie(4, "Th4: sarcina terminata\n");

            // SINCRONIZARE (isAlive + sleep): Th4 asteapta cat timp Th2 este activ
            while (th2.isAlive()) {
                pauza(20);
            }
            afiseazaLent("Th4 - Grupa: " + grupa);
        }
    }
}

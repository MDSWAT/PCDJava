import java.awt.GraphicsEnvironment;

/**
 * Lucrarea de laborator nr. 2 - Varianta 3
 * Gruparea firelor de executie. Modificarea prioritatii.
 *
 * Pornire:
 *   java Main           -> deschide interfata grafica
 *   java Main consola   -> ruleaza nivelul mediu si avansat in consola
 */
public class Main {
    public static void main(String[] args) throws InterruptedException {
        boolean consola = (args.length > 0 && args[0].equalsIgnoreCase("consola"))
                || GraphicsEnvironment.isHeadless();

        if (consola) {
            Rezolvare rezolvare = new Rezolvare(System.out::println);
            rezolvare.nivelMediu();
            rezolvare.nivelAvansat();
        } else {
            Rezolvare.deschideFereastra();
        }
    }
}

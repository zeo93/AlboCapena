package com.marco.albocapena;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Logica di rilevamento delle nuove pubblicazioni (senza dipendenze Android,
 * così è testabile su JVM). La numerazione dell'albo riparte ogni anno,
 * quindi una pubblicazione è identificata da (anno, numero).
 */
public class AlboNovita {

    /** Anno di una pubblicazione, dalla data di inizio pubblicazione (dd-MM-yyyy). */
    public static int annoDi(Publication p) {
        String[] parti = p.pubblicataDal.split("-");
        try {
            return parti.length == 3 ? Integer.parseInt(parti[2]) : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static int numeroDi(Publication p) {
        try {
            return Integer.parseInt(p.numero);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** true se (anno, numero) è successivo a (ultimoAnno, ultimoNumero). */
    public static boolean piuRecente(int anno, int numero, int ultimoAnno, int ultimoNumero) {
        if (anno != ultimoAnno) {
            return anno > ultimoAnno;
        }
        return numero > ultimoNumero;
    }

    /** [annoMax, numeroMax] tra le pubblicazioni date; [0,0] se lista vuota. */
    public static int[] massimo(List<Publication> pubblicazioni) {
        int anno = 0;
        int numero = 0;
        for (Publication p : pubblicazioni) {
            int a = annoDi(p);
            int n = numeroDi(p);
            if (piuRecente(a, n, anno, numero)) {
                anno = a;
                numero = n;
            }
        }
        return new int[]{anno, numero};
    }

    /**
     * Pubblicazioni successive all'ultimo visto e del tipo selezionato,
     * ordinate dalla più importante. Un set di tipi vuoto vale "tutti".
     */
    public static List<Publication> daNotificare(List<Publication> pubblicazioni,
                                                 int ultimoAnno, int ultimoNumero,
                                                 Set<String> tipiSelezionati) {
        List<Publication> nuove = new ArrayList<>();
        for (Publication p : pubblicazioni) {
            if (piuRecente(annoDi(p), numeroDi(p), ultimoAnno, ultimoNumero)
                    && (tipiSelezionati.isEmpty() || tipiSelezionati.contains(p.tipo))) {
                nuove.add(p);
            }
        }
        nuove.sort((a, b) -> Importanza.punteggio(b) - Importanza.punteggio(a));
        return nuove;
    }
}

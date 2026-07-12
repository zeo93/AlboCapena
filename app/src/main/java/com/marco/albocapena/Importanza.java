package com.marco.albocapena;

import java.util.Locale;

/**
 * Punteggio di importanza di una pubblicazione, calcolato in locale da
 * peso del tipo + parole chiave nel titolo. Non ha pretese di esattezza:
 * serve a portare in alto ciò che più probabilmente tocca il cittadino
 * (divieti, chiusure, scadenze, concorsi, contributi).
 */
public class Importanza {

    public static final int BASSA = 0;
    public static final int MEDIA = 1;
    public static final int ALTA = 2;

    /** Parole che indicano impatto diretto e immediato sul cittadino. */
    private static final String[] CHIAVI_ALTE = {
            "divieto", "chiusura", "chiuso", "sospension", "interruzion",
            "transito", "sosta", "viabilit", "traffico", "circolazione",
            "idric", "acqua", "elettric", "gas", "scuol", "asilo",
            "emergenz", "urgent", "allerta", "incendi", "sismic",
            "sanitar", "potabil", "rimozione",
    };

    /** Parole che indicano opportunità o scadenze rilevanti. */
    private static final String[] CHIAVI_MEDIE = {
            "concorso", "assunzion", "selezion", "graduatoria", "borsa di studio",
            "contribut", "bonus", "agevolazion", "esenzion", "rimbors",
            "avviso pubblico", "manifestazione di interesse", "bando",
            "tari", "imu", "tribut", "tassa", "canone",
            "elezion", "referendum", "elettoral",
            "mensa", "trasporto scolastic", "iscrizion",
    };

    public static int punteggio(Publication p) {
        int s = pesoTipo(p.tipo);
        String titolo = p.titolo.toLowerCase(Locale.ITALY);
        int extra = 0;
        for (String k : CHIAVI_ALTE) {
            if (titolo.contains(k)) {
                extra += 15;
            }
        }
        for (String k : CHIAVI_MEDIE) {
            if (titolo.contains(k)) {
                extra += 8;
            }
        }
        return s + Math.min(extra, 30);
    }

    public static int livello(Publication p) {
        int s = punteggio(p);
        if (s >= 55) {
            return ALTA;
        }
        return s >= 25 ? MEDIA : BASSA;
    }

    private static int pesoTipo(String tipo) {
        switch (tipo) {
            case "ORDINANZA":
                return 45;
            case "BANDO DI CONCORSO":
                return 55;
            case "REGOLAMENTO COMUNALE":
            case "STATUTO COMUNALE":
                return 40;
            case "AVVISO":
                return 30;
            case "MANIFESTO":
            case "GRADUATORIA":
            case "DECRETO":
            case "PROGRAMMA ELETTORALE":
                return 25;
            case "PROVVEDIMENTO":
                return 22;
            case "DELIBERAZIONI":
                return 18;
            case "DETERMINAZIONI":
                return 12;
            case "PERMESSO DI COSTRUIRE":
            case "AVVISO DI ACCERTAMENTO":
                return 10;
            case "ELENCO":
            case "NOTIFICA":
            case "VERBALE DI CONTRAVVENZIONE":
                return 8;
            case "CANCELLAZIONE PER IRREPERIBILITA'":
            case "PUBBLICAZIONI DI MATRIMONIO":
                return 5;
            default:
                return 15;
        }
    }
}

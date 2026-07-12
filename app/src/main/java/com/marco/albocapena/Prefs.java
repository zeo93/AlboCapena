package com.marco.albocapena;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/** Preferenze dell'app (notifiche e ultimo stato visto). */
public class Prefs {

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("albocapena", Context.MODE_PRIVATE);
    }

    // ---- Notifiche ----

    public static boolean notificheAttive(Context c) {
        return p(c).getBoolean("notifiche", false);
    }

    public static void setNotificheAttive(Context c, boolean attive) {
        p(c).edit().putBoolean("notifiche", attive).apply();
    }

    /** Nomi dei tipi per cui l'utente vuole la notifica. */
    public static Set<String> tipiNotifica(Context c) {
        return new HashSet<>(p(c).getStringSet("notif_tipi", new HashSet<>()));
    }

    public static void setTipiNotifica(Context c, Set<String> tipi) {
        p(c).edit().putStringSet("notif_tipi", new HashSet<>(tipi)).apply();
    }

    // ---- Ultima pubblicazione vista (per rilevare le novità) ----

    /** [anno, numero]; [0,0] se mai impostato. */
    public static int[] ultimoVisto(Context c) {
        return new int[]{p(c).getInt("visto_anno", 0), p(c).getInt("visto_num", 0)};
    }

    public static void setUltimoVisto(Context c, int anno, int numero) {
        int[] attuale = ultimoVisto(c);
        // Non torna mai indietro
        if (AlboNovita.piuRecente(anno, numero, attuale[0], attuale[1])) {
            p(c).edit().putInt("visto_anno", anno).putInt("visto_num", numero).apply();
        }
    }
}

package com.marco.albocapena;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Controllo periodico (due volte al giorno) delle nuove pubblicazioni:
 * scarica la prima pagina dell'albo e notifica quelle dei tipi scelti
 * dall'utente, più importanti in testa.
 */
public class AlboWorker extends Worker {

    private static final String NOME = "controllo_albo";

    public AlboWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    /** Pianifica (o conferma) il controllo ogni 12 ore. */
    public static void pianifica(Context c) {
        PeriodicWorkRequest richiesta = new PeriodicWorkRequest.Builder(
                AlboWorker.class, 12, TimeUnit.HOURS)
                .setConstraints(new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build())
                .build();
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(
                NOME, ExistingPeriodicWorkPolicy.KEEP, richiesta);
    }

    public static void annulla(Context c) {
        WorkManager.getInstance(c).cancelUniqueWork(NOME);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context c = getApplicationContext();
        if (!Prefs.notificheAttive(c)) {
            return Result.success();
        }
        try {
            AlboClient client = new AlboClient();
            client.init();
            AlboParser.ListPage pagina = AlboParser.parseList(client.listAll());
            if (pagina.pubblicazioni.isEmpty()) {
                return Result.retry();
            }

            int[] visto = Prefs.ultimoVisto(c);
            int[] massimo = AlboNovita.massimo(pagina.pubblicazioni);

            if (visto[0] == 0) {
                // Primo controllo: memorizza lo stato senza notificare il pregresso
                Prefs.setUltimoVisto(c, massimo[0], massimo[1]);
                return Result.success();
            }

            Set<String> tipi = Prefs.tipiNotifica(c);
            List<Publication> nuove = AlboNovita.daNotificare(
                    pagina.pubblicazioni, visto[0], visto[1], tipi);
            NotificationHelper.notificaNuove(c, nuove);

            Prefs.setUltimoVisto(c, massimo[0], massimo[1]);
            return Result.success();
        } catch (Exception e) {
            return Result.retry();
        }
    }
}

package com.marco.albocapena;

import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Coordina il client: mantiene lo stato della ricerca corrente (che deve
 * rispecchiare quello lato server) e lo ripristina se la sessione scade.
 */
public class AlboRepository {

    private static AlboRepository instance;

    public static synchronized AlboRepository get() {
        if (instance == null) {
            instance = new AlboRepository();
        }
        return instance;
    }

    public interface ListCallback {
        void onResult(List<Publication> pubblicazioni, int pagina, int totalePagine,
                      List<TipoAtto> tipi, String errore);
    }

    public interface DetailCallback {
        void onResult(PublicationDetail dettaglio, String errore);
    }

    public interface UrlCallback {
        void onResult(String url, String errore);
    }

    private final AlboClient client = new AlboClient();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    // Stato della ricerca corrente (vuoto = lista completa)
    private String oggetto = "";
    private String tipoId = "";
    private String dal = "";
    private String al = "";
    private int paginaCorrente = 1;

    private List<TipoAtto> tipiCache = new ArrayList<>();

    public List<TipoAtto> getTipi() {
        return tipiCache;
    }

    public boolean isFiltroAttivo() {
        return !oggetto.isEmpty() || !tipoId.isEmpty() || !dal.isEmpty() || !al.isEmpty();
    }

    /** Imposta i filtri e ricarica dalla prima pagina. */
    public void cerca(String oggetto, String tipoId, String dal, String al, ListCallback cb) {
        this.oggetto = oggetto == null ? "" : oggetto.trim();
        this.tipoId = tipoId == null ? "" : tipoId.trim();
        this.dal = dal == null ? "" : dal.trim();
        this.al = al == null ? "" : al.trim();
        carica(1, true, cb);
    }

    /** Azzera i filtri e ricarica tutto. */
    public void reset(ListCallback cb) {
        cerca("", "", "", "", cb);
    }

    /** Carica (o ricarica) la pagina indicata della lista corrente. */
    public void carica(int pagina, boolean nuovaSessione, ListCallback cb) {
        executor.execute(() -> {
            try {
                String html = caricaPagina(pagina, nuovaSessione);
                AlboParser.ListPage page = AlboParser.parseList(html);
                if (!page.tipi.isEmpty()) {
                    tipiCache = page.tipi;
                }
                paginaCorrente = pagina;
                int tot = page.totalePagine;
                main.post(() -> cb.onResult(page.pubblicazioni, pagina, tot, tipiCache, null));
            } catch (Exception e) {
                main.post(() -> cb.onResult(null, pagina, 0, tipiCache, messaggio(e)));
            }
        });
    }

    /** Apre la scheda di una pubblicazione della lista corrente. */
    public void dettaglio(Publication p, DetailCallback cb) {
        executor.execute(() -> {
            try {
                String html;
                try {
                    html = client.detail(p.numRiga);
                } catch (Exception e) {
                    // Sessione scaduta: la ripristina e riprova
                    ripristinaStato();
                    html = client.detail(p.numRiga);
                }
                PublicationDetail d = AlboParser.parseDetail(html);
                if (d.titolo.isEmpty() && d.allegati.isEmpty()) {
                    // Risposta inattesa (probabile sessione persa): un solo retry completo
                    ripristinaStato();
                    d = AlboParser.parseDetail(client.detail(p.numRiga));
                }
                PublicationDetail dett = d;
                main.post(() -> cb.onResult(dett, null));
            } catch (Exception e) {
                main.post(() -> cb.onResult(null, messaggio(e)));
            }
        });
    }

    /** Risolve l'URL di download di un allegato (va chiamato dopo dettaglio()). */
    public void urlAllegato(Attachment a, UrlCallback cb) {
        executor.execute(() -> {
            try {
                String url = client.attachmentUrl(a);
                main.post(() -> cb.onResult(url, null));
            } catch (Exception e) {
                main.post(() -> cb.onResult(null, messaggio(e)));
            }
        });
    }

    private String caricaPagina(int pagina, boolean nuovaSessione) throws Exception {
        if (nuovaSessione || !client.hasSession()) {
            client.init();
        }
        try {
            return richiedi(pagina);
        } catch (Exception e) {
            // Sessione scaduta: nuova sessione e retry
            client.init();
            return richiedi(pagina);
        }
    }

    private String richiedi(int pagina) throws Exception {
        String html = isFiltroAttivo()
                ? client.search(oggetto, tipoId, dal, al)
                : client.listAll();
        if (pagina > 1) {
            html = client.page(pagina);
        }
        return html;
    }

    /** Riporta il server allo stato corrente (ricerca + pagina). */
    private void ripristinaStato() throws Exception {
        client.init();
        richiedi(paginaCorrente);
    }

    private static String messaggio(Exception e) {
        String m = e.getMessage();
        return m == null || m.isEmpty() ? e.getClass().getSimpleName() : m;
    }
}

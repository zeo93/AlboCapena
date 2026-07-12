package com.marco.albocapena;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Client per l'albo pretorio online del Comune di Capena (piattaforma eGov/HBL).
 *
 * Protocollo: una POST iniziale a EGHOMEPAGE.HBL apre la sessione e restituisce
 * l'URL di sessione (meta "jb"); le chiamate successive sono POST a quell'URL con
 * body testuale "&F=<funzione>&<arg>=<valore>...". Lo stato della lista (ricerca
 * e pagina corrente) vive lato server.
 */
public class AlboClient {

    public static final String BASE = "https://www.comune.capena.rm.it";
    private static final String HOME = BASE + "/EG0/EGHOMEPAGE.HBL";
    private static final String INIT_BODY = "ss=1&F=MC09&en=e1143&freeze=1";
    private static final String UA = "Mozilla/5.0 (Linux; Android 13) AlboCapena";

    private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    private String sessionPath;
    private boolean listaAvviata;

    /** Apre la sessione e restituisce l'HTML iniziale (contiene anche il menu). */
    public synchronized void init() throws Exception {
        sessionPath = null;
        listaAvviata = false;
        String html = post(HOME, INIT_BODY, "application/x-www-form-urlencoded");
        Matcher m = Pattern.compile("<meta name=\"jb\" content=\"([^\"]+)\"").matcher(html);
        if (!m.find()) {
            throw new Exception("Sessione albo non disponibile");
        }
        sessionPath = m.group(1);
    }

    public synchronized boolean hasSession() {
        return sessionPath != null;
    }

    /** Lista completa, pagina 1 (F=MC01). */
    public String listAll() throws Exception {
        String html = call("&F=MC01");
        listaAvviata = true;
        return html;
    }

    /**
     * Ricerca (F=MC03). Tutti i parametri possono essere vuoti.
     * Le date sono in formato ISO (yyyy-MM-dd).
     * Il server ignora MC03 finché il modulo lista non è stato avviato
     * con MC01 nella stessa sessione, quindi lo garantisce prima.
     */
    public String search(String oggetto, String tipoId, String dal, String al) throws Exception {
        if (!listaAvviata) {
            listAll();
        }
        return call("&F=MC03&1=&2=&3=" + enc(dal) + "&4=" + enc(al)
                + "&5=&6=" + enc(oggetto) + "&7=&8=&9=&10=&11=&12=&13=" + enc(tipoId));
    }

    /** Salta alla pagina indicata della lista corrente (F=PMC02). */
    public String page(int pagina) throws Exception {
        return call("&F=PMC02&1=" + pagina);
    }

    /** Scheda di dettaglio della riga indicata (F=MC02, indice globale 1-based). */
    public String detail(int numRiga) throws Exception {
        return call("&F=MC02&NUMRIGA=" + numRiga);
    }

    /**
     * URL di download di un allegato della scheda corrente
     * (F=MC98 documento principale, F=MC99 altri allegati).
     * Risposta JSON: {"K":"000","PATH":"https://..."}.
     */
    public String attachmentUrl(Attachment a) throws Exception {
        String json = call("&F=" + (a.principale ? "MC98" : "MC99") + "&NUMRIG=" + a.numRig);
        Matcher k = Pattern.compile("\"K\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        Matcher p = Pattern.compile("\"PATH\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        if (k.find() && "000".equals(k.group(1)) && p.find() && !p.group(1).isEmpty()) {
            return p.group(1).replace("\\/", "/");
        }
        throw new Exception("Allegato non disponibile");
    }

    private synchronized String call(String body) throws Exception {
        if (sessionPath == null) {
            init();
        }
        return post(BASE + sessionPath, body, "text/plain;charset=UTF-8; boundary=AZazAZ");
    }

    private String post(String url, String body, String contentType) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);
        conn.setRequestProperty("User-Agent", UA);
        conn.setRequestProperty("Content-Type", contentType);
        applyCookies(conn, url);
        try (OutputStream out = conn.getOutputStream()) {
            out.write(body.getBytes(StandardCharsets.UTF_8));
        }
        int code = conn.getResponseCode();
        storeCookies(conn, url);
        if (code != 200) {
            conn.disconnect();
            throw new Exception("HTTP " + code);
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            char[] buf = new char[8192];
            int n;
            while ((n = r.read(buf)) > 0) {
                sb.append(buf, 0, n);
            }
        }
        conn.disconnect();
        return sb.toString();
    }

    private void applyCookies(HttpURLConnection conn, String url) throws Exception {
        List<HttpCookie> list = cookies.getCookieStore().get(new URI(url));
        if (!list.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (HttpCookie c : list) {
                if (sb.length() > 0) {
                    sb.append("; ");
                }
                sb.append(c.getName()).append('=').append(c.getValue());
            }
            conn.setRequestProperty("Cookie", sb.toString());
        }
    }

    private void storeCookies(HttpURLConnection conn, String url) throws Exception {
        Map<String, List<String>> headers = conn.getHeaderFields();
        if (headers != null) {
            cookies.put(new URI(url), headers);
        }
    }

    private static String enc(String s) {
        if (s == null) {
            return "";
        }
        // Il server legge il body come testo: bastano gli escape dei separatori
        return s.replace("&", " ").replace("=", " ").trim();
    }
}

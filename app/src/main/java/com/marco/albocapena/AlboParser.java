package com.marco.albocapena;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Estrae pubblicazioni, tipi e dettagli dall'HTML dell'albo pretorio eGov. */
public class AlboParser {

    /** Risultato del parsing di una pagina di lista. */
    public static class ListPage {
        public List<Publication> pubblicazioni = new ArrayList<>();
        public int totalePagine = 1;
        public List<TipoAtto> tipi = new ArrayList<>();
    }

    private static final Pattern NUMRIGA = Pattern.compile("MC02\\('?(\\d+)'?\\)");
    private static final Pattern NUMERO = Pattern.compile("Pubblicazione n\\.\\s*(\\d+)");
    private static final Pattern ATTO = Pattern.compile("Atto n\\.\\s*(\\S+)\\s+del\\s+([0-9-]+)");
    private static final Pattern REGISTRO = Pattern.compile("Registro generale n\\.\\s*(\\S+)\\s+del\\s+([0-9-]+)");
    private static final Pattern PERIODO = Pattern.compile("Pubblicazione dal\\s+([0-9-]+)\\s+al\\s+([0-9-]+)");

    public static ListPage parseList(String html) {
        Document doc = Jsoup.parse(html);
        ListPage page = new ListPage();

        for (Element link : doc.select("a[onclick~=MC02\\(]")) {
            Matcher riga = NUMRIGA.matcher(link.attr("onclick"));
            if (!riga.find()) {
                continue;
            }
            Publication p = new Publication();
            p.numRiga = Integer.parseInt(riga.group(1));
            p.titolo = clean(link.text());

            // La card che contiene il link ha anche numero e metadati
            Element card = link.closest(".card-body");
            String testo = card != null ? card.text() : "";
            p.numero = group1(NUMERO, testo);
            Matcher atto = ATTO.matcher(testo);
            if (atto.find()) {
                p.attoNumero = atto.group(1);
                p.attoData = atto.group(2);
            }
            Matcher reg = REGISTRO.matcher(testo);
            if (reg.find()) {
                p.registroNumero = reg.group(1);
                p.registroData = reg.group(2);
            }
            Matcher per = PERIODO.matcher(testo);
            if (per.find()) {
                p.pubblicataDal = per.group(1);
                p.pubblicataAl = per.group(2);
            }
            if (card != null) {
                for (Element span : card.select("span")) {
                    String s = span.text().trim();
                    if (s.startsWith("Mittente:")) {
                        p.mittente = clean(s.substring("Mittente:".length()));
                    } else if (s.startsWith("Tipo:")) {
                        p.tipo = clean(s.substring("Tipo:".length()));
                    }
                }
            }
            page.pubblicazioni.add(p);
        }

        Element tot = doc.getElementById("totalePagine");
        if (tot != null) {
            try {
                page.totalePagine = Integer.parseInt(tot.text().trim());
            } catch (NumberFormatException ignored) {
            }
        }

        for (Element opt : doc.select("select#tipo_atto option")) {
            String value = opt.attr("value").trim();
            String nome = clean(opt.text());
            if (!value.isEmpty() && !nome.isEmpty()) {
                page.tipi.add(new TipoAtto(value, nome));
            }
        }
        return page;
    }

    public static PublicationDetail parseDetail(String html) {
        Document doc = Jsoup.parse(html);
        PublicationDetail d = new PublicationDetail();

        Element h1 = doc.selectFirst("h1");
        if (h1 != null) {
            d.numeroAnno = clean(h1.text());
        }
        Element h5 = doc.selectFirst("h5[data-element=service-title]");
        if (h5 != null) {
            d.titolo = clean(h5.text());
        }

        Element info = doc.selectFirst("section#informazioni .richtext-wrapper");
        if (info != null) {
            d.infoHtml = info.html();
        }

        // Sezione date: due blocchi calendario, inizio e fine pubblicazione
        List<String> date = new ArrayList<>();
        for (Element strong : doc.select("section#date .calendar-date-day strong")) {
            date.add(strong.text().trim());
        }
        if (date.size() >= 1) {
            d.pubblicataDal = date.get(0);
        }
        if (date.size() >= 2) {
            d.pubblicataAl = date.get(1);
        }

        int idxMain = 0;
        int idxOther = 0;
        for (Element a : doc.select("section#allegati a[onclick]")) {
            String onclick = a.attr("onclick");
            boolean principale = onclick.contains("MC98");
            if (!principale && !onclick.contains("MC99")) {
                continue;
            }
            Matcher m = Pattern.compile("MC9[89]\\('?(\\d+)'?\\)").matcher(onclick);
            int idx = m.find() ? Integer.parseInt(m.group(1))
                    : (principale ? ++idxMain : ++idxOther);
            String nome = clean(a.text());
            String formato = nome.toLowerCase().endsWith(".pdf") ? "PDF" : "";
            d.allegati.add(new Attachment(principale, idx, nome, formato));
        }
        return d;
    }

    private static String group1(Pattern p, String s) {
        Matcher m = p.matcher(s);
        return m.find() ? m.group(1) : "";
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace(' ', ' ').trim().replaceAll("\\s+", " ");
    }
}

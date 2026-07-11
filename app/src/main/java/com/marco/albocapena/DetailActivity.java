package com.marco.albocapena;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class DetailActivity extends AppCompatActivity {

    public static final String EXTRA_PUB = "pub";

    private final AlboRepository repo = AlboRepository.get();
    private Publication pub;

    private ProgressBar progress;
    private View content;
    private TextView numeroAnno;
    private TextView titolo;
    private TextView info;
    private TextView periodo;
    private TextView allegatiTitolo;
    private LinearLayout allegatiBox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        progress = findViewById(R.id.progress);
        content = findViewById(R.id.content);
        numeroAnno = findViewById(R.id.numero_anno);
        titolo = findViewById(R.id.titolo);
        info = findViewById(R.id.info);
        periodo = findViewById(R.id.periodo);
        allegatiTitolo = findViewById(R.id.allegati_titolo);
        allegatiBox = findViewById(R.id.allegati_box);

        pub = (Publication) getIntent().getSerializableExtra(EXTRA_PUB);
        if (pub == null) {
            finish();
            return;
        }
        setTitle(getString(R.string.pubblicazione_n, pub.numero));
        carica();
    }

    private void carica() {
        progress.setVisibility(View.VISIBLE);
        content.setVisibility(View.GONE);
        repo.dettaglio(pub, (dettaglio, errore) -> {
            progress.setVisibility(View.GONE);
            if (errore != null || dettaglio == null) {
                Toast.makeText(this, getString(R.string.errore_caricamento,
                        errore != null ? errore : "?"), Toast.LENGTH_LONG).show();
                mostraDatiBase();
                return;
            }
            mostra(dettaglio);
        });
    }

    /** Se la scheda non arriva, mostra almeno i dati già noti dalla lista. */
    private void mostraDatiBase() {
        content.setVisibility(View.VISIBLE);
        numeroAnno.setText(getString(R.string.pubblicazione_n, pub.numero));
        titolo.setText(pub.titolo);
        StringBuilder sb = new StringBuilder();
        if (!pub.mittente.isEmpty()) {
            sb.append(getString(R.string.mittente, pub.mittente)).append('\n');
        }
        if (!pub.tipo.isEmpty()) {
            sb.append(getString(R.string.tipo, pub.tipo));
        }
        info.setText(sb.toString().trim());
        if (!pub.pubblicataDal.isEmpty()) {
            periodo.setText(getString(R.string.dal_al, pub.pubblicataDal, pub.pubblicataAl));
        }
        allegatiTitolo.setVisibility(View.GONE);
    }

    private void mostra(PublicationDetail d) {
        content.setVisibility(View.VISIBLE);
        numeroAnno.setText(d.numeroAnno.isEmpty()
                ? getString(R.string.pubblicazione_n, pub.numero) : d.numeroAnno);
        titolo.setText(d.titolo.isEmpty() ? pub.titolo : d.titolo);
        if (!d.infoHtml.isEmpty()) {
            info.setText(Html.fromHtml(d.infoHtml, Html.FROM_HTML_MODE_COMPACT));
        } else {
            info.setVisibility(View.GONE);
        }
        String dal = d.pubblicataDal.isEmpty() ? pub.pubblicataDal : d.pubblicataDal;
        String al = d.pubblicataAl.isEmpty() ? pub.pubblicataAl : d.pubblicataAl;
        if (!dal.isEmpty()) {
            periodo.setText(getString(R.string.dal_al, dal, al));
        } else {
            periodo.setVisibility(View.GONE);
        }

        allegatiBox.removeAllViews();
        if (d.allegati.isEmpty()) {
            allegatiTitolo.setVisibility(View.GONE);
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Attachment a : d.allegati) {
            View row = inflater.inflate(R.layout.item_attachment, allegatiBox, false);
            TextView nome = row.findViewById(R.id.nome);
            TextView etichetta = row.findViewById(R.id.etichetta);
            nome.setText(a.nome);
            etichetta.setText(a.principale
                    ? R.string.documento_principale : R.string.altro_allegato);
            row.setOnClickListener(v -> apriAllegato(a));
            allegatiBox.addView(row);
        }
    }

    private void apriAllegato(Attachment a) {
        Toast.makeText(this, R.string.apertura_allegato, Toast.LENGTH_SHORT).show();
        repo.urlAllegato(a, (url, errore) -> {
            if (url == null) {
                Toast.makeText(this, getString(R.string.errore_caricamento,
                        errore != null ? errore : "?"), Toast.LENGTH_LONG).show();
                return;
            }
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception e) {
                Toast.makeText(this, R.string.nessuna_app_pdf, Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}

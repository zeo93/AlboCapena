package com.marco.albocapena;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private final AlboRepository repo = AlboRepository.get();
    private PublicationAdapter adapter;
    private SwipeRefreshLayout swipe;
    private ChipGroup chips;
    private TextView emptyView;
    private TextView filtroAttivo;

    private final List<TipoAtto> tipi = new ArrayList<>();
    private int paginaCorrente = 1;
    private int totalePagine = 1;
    private boolean caricamento = false;
    private String chipTipoId = "";

    // Filtri del dialog di ricerca
    private String ricercaTitolo = "";
    private String ricercaTipoId = "";
    private String ricercaDal = "";
    private String ricercaAl = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        swipe = findViewById(R.id.swipe);
        chips = findViewById(R.id.chips_tipo);
        emptyView = findViewById(R.id.empty);
        filtroAttivo = findViewById(R.id.filtro_attivo);

        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PublicationAdapter(this::apriDettaglio);
        list.setAdapter(adapter);

        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView rv, int dx, int dy) {
                if (dy <= 0 || caricamento || paginaCorrente >= totalePagine) {
                    return;
                }
                LinearLayoutManager lm = (LinearLayoutManager) rv.getLayoutManager();
                if (lm != null && lm.findLastVisibleItemPosition() >= adapter.getItemCount() - 3) {
                    caricaPagina(paginaCorrente + 1, false);
                }
            }
        });

        swipe.setOnRefreshListener(() -> caricaPagina(1, true));

        caricaPagina(1, true);
        UpdateChecker.checkOnStartup(this);
        if (Prefs.notificheAttive(this)) {
            AlboWorker.pianifica(this);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_search) {
            mostraDialogRicerca();
            return true;
        } else if (id == R.id.action_refresh) {
            caricaPagina(1, true);
            return true;
        } else if (id == R.id.action_sort) {
            boolean attivo = !item.isChecked();
            item.setChecked(attivo);
            adapter.setPerImportanza(attivo);
            return true;
        } else if (id == R.id.action_notifiche) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.action_update) {
            controllaAggiornamenti();
            return true;
        } else if (id == R.id.action_info) {
            mostraInfo();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void caricaPagina(int pagina, boolean daCapo) {
        caricamento = true;
        if (daCapo) {
            swipe.setRefreshing(true);
        }
        boolean append = pagina > 1;
        // Il filtro effettivo è quello del dialog, oppure il chip del tipo
        String tipo = !ricercaTipoId.isEmpty() ? ricercaTipoId : chipTipoId;
        AlboRepository.ListCallback cb = (pubblicazioni, pag, tot, tipiServer, errore) -> {
            caricamento = false;
            swipe.setRefreshing(false);
            if (errore != null) {
                Toast.makeText(this, getString(R.string.errore_caricamento, errore),
                        Toast.LENGTH_LONG).show();
                aggiornaVuoto();
                return;
            }
            paginaCorrente = pag;
            totalePagine = Math.max(tot, 1);
            if (append) {
                adapter.aggiungi(pubblicazioni);
            } else {
                adapter.imposta(pubblicazioni);
            }
            if (tipi.isEmpty() && tipiServer != null && !tipiServer.isEmpty()) {
                tipi.clear();
                tipi.addAll(tipiServer);
                costruisciChips();
            }
            // Con la lista completa in mano, memorizza l'ultima pubblicazione
            // vista: il controllo in background notificherà solo le successive
            if (pag == 1 && !append && ricercaTitolo.isEmpty() && tipo.isEmpty()
                    && ricercaDal.isEmpty() && ricercaAl.isEmpty()
                    && pubblicazioni != null && !pubblicazioni.isEmpty()) {
                int[] massimo = AlboNovita.massimo(pubblicazioni);
                Prefs.setUltimoVisto(this, massimo[0], massimo[1]);
            }
            aggiornaEtichettaFiltro();
            aggiornaVuoto();
        };
        if (append) {
            repo.carica(pagina, false, cb);
        } else {
            repo.cerca(ricercaTitolo, tipo, ricercaDal, ricercaAl, cb);
        }
    }

    private void costruisciChips() {
        chips.removeAllViews();
        chips.addView(creaChip(getString(R.string.tutte), ""));
        for (TipoAtto t : tipi) {
            chips.addView(creaChip(t.nome, t.id));
        }
        aggiornaChipSelezionato();
    }

    private Chip creaChip(String nome, String tipoId) {
        Chip chip = new Chip(this, null,
                com.google.android.material.R.attr.chipStyle);
        chip.setText(nome);
        chip.setCheckable(true);
        chip.setTag(tipoId);
        chip.setOnClickListener(v -> {
            chipTipoId = tipoId;
            // Il chip sostituisce l'eventuale tipo scelto nel dialog
            ricercaTipoId = "";
            aggiornaChipSelezionato();
            caricaPagina(1, true);
        });
        return chip;
    }

    private void aggiornaChipSelezionato() {
        String attivo = !ricercaTipoId.isEmpty() ? ricercaTipoId : chipTipoId;
        for (int i = 0; i < chips.getChildCount(); i++) {
            Chip c = (Chip) chips.getChildAt(i);
            c.setChecked(attivo.equals(c.getTag()));
        }
    }

    private void aggiornaEtichettaFiltro() {
        List<String> parti = new ArrayList<>();
        if (!ricercaTitolo.isEmpty()) {
            parti.add("\"" + ricercaTitolo + "\"");
        }
        String tipoId = !ricercaTipoId.isEmpty() ? ricercaTipoId : chipTipoId;
        if (!tipoId.isEmpty()) {
            for (TipoAtto t : tipi) {
                if (t.id.equals(tipoId)) {
                    parti.add(t.nome);
                    break;
                }
            }
        }
        if (!ricercaDal.isEmpty() || !ricercaAl.isEmpty()) {
            parti.add((ricercaDal.isEmpty() ? "..." : inverti(ricercaDal))
                    + " – " + (ricercaAl.isEmpty() ? "..." : inverti(ricercaAl)));
        }
        if (parti.isEmpty()) {
            filtroAttivo.setVisibility(View.GONE);
        } else {
            filtroAttivo.setVisibility(View.VISIBLE);
            filtroAttivo.setText(getString(R.string.filtro_attivo, String.join(" · ", parti)));
        }
    }

    private void aggiornaVuoto() {
        emptyView.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private void apriDettaglio(Publication p) {
        Intent i = new Intent(this, DetailActivity.class);
        i.putExtra(DetailActivity.EXTRA_PUB, p);
        startActivity(i);
    }

    // ---------------- Dialog di ricerca ----------------

    private void mostraDialogRicerca() {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_search, null);
        TextInputEditText campoTitolo = v.findViewById(R.id.campo_titolo);
        AutoCompleteTextView campoTipo = v.findViewById(R.id.campo_tipo);
        TextInputEditText campoDal = v.findViewById(R.id.campo_dal);
        TextInputEditText campoAl = v.findViewById(R.id.campo_al);

        campoTitolo.setText(ricercaTitolo);

        List<String> nomiTipi = new ArrayList<>();
        nomiTipi.add(getString(R.string.tutte));
        for (TipoAtto t : tipi) {
            nomiTipi.add(t.nome);
        }
        campoTipo.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, nomiTipi));
        String tipoCorrente = !ricercaTipoId.isEmpty() ? ricercaTipoId : chipTipoId;
        campoTipo.setText(getString(R.string.tutte), false);
        for (TipoAtto t : tipi) {
            if (t.id.equals(tipoCorrente)) {
                campoTipo.setText(t.nome, false);
                break;
            }
        }

        campoDal.setText(inverti(ricercaDal));
        campoAl.setText(inverti(ricercaAl));
        campoDal.setOnClickListener(x -> scegliData(campoDal));
        campoAl.setOnClickListener(x -> scegliData(campoAl));

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.cerca)
                .setView(v)
                .setPositiveButton(R.string.cerca, (d, w) -> {
                    ricercaTitolo = testo(campoTitolo);
                    ricercaDal = inverti(testo(campoDal));
                    ricercaAl = inverti(testo(campoAl));
                    ricercaTipoId = "";
                    String nomeTipo = campoTipo.getText().toString().trim();
                    for (TipoAtto t : tipi) {
                        if (t.nome.equals(nomeTipo)) {
                            ricercaTipoId = t.id;
                            break;
                        }
                    }
                    chipTipoId = "";
                    aggiornaChipSelezionato();
                    caricaPagina(1, true);
                })
                .setNegativeButton(R.string.annulla, null)
                .setNeutralButton(R.string.azzera, (d, w) -> {
                    ricercaTitolo = "";
                    ricercaTipoId = "";
                    ricercaDal = "";
                    ricercaAl = "";
                    chipTipoId = "";
                    aggiornaChipSelezionato();
                    caricaPagina(1, true);
                })
                .show();
    }

    private void scegliData(TextInputEditText campo) {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, y, m, d) ->
                campo.setText(String.format(Locale.ITALY, "%02d-%02d-%04d", d, m + 1, y)),
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private static String testo(TextInputEditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }

    /** Converte dd-MM-yyyy <-> yyyy-MM-dd (il server usa il formato ISO). */
    private static String inverti(String data) {
        String[] p = data.split("-");
        if (p.length == 3) {
            return p[2] + "-" + p[1] + "-" + p[0];
        }
        return data;
    }

    // ---------------- Menu secondari ----------------

    private void controllaAggiornamenti() {
        Toast.makeText(this, R.string.controlla_aggiornamenti, Toast.LENGTH_SHORT).show();
        UpdateChecker.checkAsync(this, (update, error) -> {
            if (update != null) {
                UpdateChecker.showUpdateDialog(this, update);
            } else {
                Toast.makeText(this,
                        error != null ? getString(R.string.errore_caricamento, error)
                                : getString(R.string.nessun_aggiornamento),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void mostraInfo() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.app_name)
                .setMessage(getString(R.string.info_app,
                        UpdateChecker.currentVersion(this), UpdateChecker.REPO))
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }
}

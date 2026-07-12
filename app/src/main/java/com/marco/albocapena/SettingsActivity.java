package com.marco.albocapena;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Impostazioni notifiche: attivazione e scelta dei tipi da segnalare. */
public class SettingsActivity extends AppCompatActivity {

    private MaterialSwitch interruttore;
    private LinearLayout boxTipi;
    private TextView caricamentoTipi;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        setTitle(R.string.notifiche);

        interruttore = findViewById(R.id.interruttore_notifiche);
        boxTipi = findViewById(R.id.box_tipi);
        caricamentoTipi = findViewById(R.id.caricamento_tipi);

        interruttore.setChecked(Prefs.notificheAttive(this));
        interruttore.setOnCheckedChangeListener((b, attive) -> {
            Prefs.setNotificheAttive(this, attive);
            if (attive) {
                chiediPermessoNotifiche();
                AlboWorker.pianifica(this);
            } else {
                AlboWorker.annulla(this);
            }
            aggiornaAbilitazioneTipi();
        });

        List<TipoAtto> tipi = AlboRepository.get().getTipi();
        if (tipi.isEmpty()) {
            // Tipi non ancora noti (es. prima apertura senza rete): li recupera
            caricamentoTipi.setVisibility(View.VISIBLE);
            AlboRepository.get().carica(1, false, (pubs, pag, tot, tipiServer, err) -> {
                caricamentoTipi.setVisibility(View.GONE);
                if (tipiServer != null && !tipiServer.isEmpty()) {
                    costruisciCheckbox(tipiServer);
                } else {
                    caricamentoTipi.setVisibility(View.VISIBLE);
                    caricamentoTipi.setText(R.string.tipi_non_disponibili);
                }
            });
        } else {
            costruisciCheckbox(tipi);
        }
    }

    private void costruisciCheckbox(List<TipoAtto> tipi) {
        Set<String> selezionati = Prefs.tipiNotifica(this);
        boolean tutti = selezionati.isEmpty();
        boxTipi.removeAllViews();
        for (TipoAtto t : tipi) {
            MaterialCheckBox cb = new MaterialCheckBox(this);
            cb.setText(t.nome);
            cb.setChecked(tutti || selezionati.contains(t.nome));
            cb.setOnCheckedChangeListener((b, checked) -> salvaSelezione());
            boxTipi.addView(cb);
        }
        aggiornaAbilitazioneTipi();
    }

    private void salvaSelezione() {
        Set<String> selezionati = new HashSet<>();
        boolean tuttiSelezionati = true;
        for (int i = 0; i < boxTipi.getChildCount(); i++) {
            MaterialCheckBox cb = (MaterialCheckBox) boxTipi.getChildAt(i);
            if (cb.isChecked()) {
                selezionati.add(cb.getText().toString());
            } else {
                tuttiSelezionati = false;
            }
        }
        // Tutti selezionati -> set vuoto ("tutti"), così i tipi nuovi restano inclusi
        Prefs.setTipiNotifica(this, tuttiSelezionati ? new HashSet<>() : selezionati);
    }

    private void aggiornaAbilitazioneTipi() {
        boolean attive = interruttore.isChecked();
        for (int i = 0; i < boxTipi.getChildCount(); i++) {
            boxTipi.getChildAt(i).setEnabled(attive);
        }
    }

    private void chiediPermessoNotifiche() {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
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

package com.marco.albocapena;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class PublicationAdapter extends RecyclerView.Adapter<PublicationAdapter.Holder> {

    public interface OnClick {
        void su(Publication p);
    }

    private final List<Publication> naturale = new ArrayList<>();
    private final List<Publication> items = new ArrayList<>();
    private final OnClick onClick;
    private boolean perImportanza = false;

    public PublicationAdapter(OnClick onClick) {
        this.onClick = onClick;
    }

    public void imposta(List<Publication> nuove) {
        naturale.clear();
        if (nuove != null) {
            naturale.addAll(nuove);
        }
        ricostruisci();
    }

    public void aggiungi(List<Publication> nuove) {
        if (nuove == null || nuove.isEmpty()) {
            return;
        }
        naturale.addAll(nuove);
        ricostruisci();
    }

    /** Ordina per punteggio di importanza invece che per data. */
    public void setPerImportanza(boolean attivo) {
        perImportanza = attivo;
        ricostruisci();
    }

    private void ricostruisci() {
        items.clear();
        items.addAll(naturale);
        if (perImportanza) {
            // Sort stabile: a pari punteggio resta l'ordine per data
            items.sort((a, b) -> Importanza.punteggio(b) - Importanza.punteggio(a));
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_publication, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Publication p = items.get(position);
        h.numero.setText(h.itemView.getContext()
                .getString(R.string.pubblicazione_n, p.numero));
        switch (Importanza.livello(p)) {
            case Importanza.ALTA:
                h.importanza.setText(R.string.importanza_alta);
                h.importanza.setTextColor(0xFFD32F2F);
                h.importanza.setVisibility(View.VISIBLE);
                break;
            case Importanza.MEDIA:
                h.importanza.setText(R.string.importanza_media);
                h.importanza.setTextColor(0xFFF57F17);
                h.importanza.setVisibility(View.VISIBLE);
                break;
            default:
                h.importanza.setVisibility(View.GONE);
                break;
        }
        h.titolo.setText(p.titolo);
        h.tipo.setText(p.tipo);
        h.mittente.setText(p.mittente);
        h.mittente.setVisibility(p.mittente.isEmpty() ? View.GONE : View.VISIBLE);
        String periodo = "";
        if (!p.pubblicataDal.isEmpty()) {
            periodo = h.itemView.getContext()
                    .getString(R.string.dal_al, p.pubblicataDal, p.pubblicataAl);
        }
        h.periodo.setText(periodo);
        h.periodo.setVisibility(periodo.isEmpty() ? View.GONE : View.VISIBLE);
        h.itemView.setOnClickListener(v -> onClick.su(p));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView numero;
        final TextView importanza;
        final TextView titolo;
        final TextView tipo;
        final TextView mittente;
        final TextView periodo;

        Holder(View v) {
            super(v);
            numero = v.findViewById(R.id.numero);
            importanza = v.findViewById(R.id.importanza);
            titolo = v.findViewById(R.id.titolo);
            tipo = v.findViewById(R.id.tipo);
            mittente = v.findViewById(R.id.mittente);
            periodo = v.findViewById(R.id.periodo);
        }
    }
}

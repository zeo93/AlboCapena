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

    private final List<Publication> items = new ArrayList<>();
    private final OnClick onClick;

    public PublicationAdapter(OnClick onClick) {
        this.onClick = onClick;
    }

    public void imposta(List<Publication> nuove) {
        items.clear();
        if (nuove != null) {
            items.addAll(nuove);
        }
        notifyDataSetChanged();
    }

    public void aggiungi(List<Publication> nuove) {
        if (nuove == null || nuove.isEmpty()) {
            return;
        }
        int start = items.size();
        items.addAll(nuove);
        notifyItemRangeInserted(start, nuove.size());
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
        final TextView titolo;
        final TextView tipo;
        final TextView mittente;
        final TextView periodo;

        Holder(View v) {
            super(v);
            numero = v.findViewById(R.id.numero);
            titolo = v.findViewById(R.id.titolo);
            tipo = v.findViewById(R.id.tipo);
            mittente = v.findViewById(R.id.mittente);
            periodo = v.findViewById(R.id.periodo);
        }
    }
}

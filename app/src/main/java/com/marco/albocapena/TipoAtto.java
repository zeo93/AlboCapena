package com.marco.albocapena;

import java.io.Serializable;

/** Tipo di pubblicazione (opzione del filtro "Tipo pubblicazione"). */
public class TipoAtto implements Serializable {

    public String id;
    public String nome;

    public TipoAtto(String id, String nome) {
        this.id = id;
        this.nome = nome;
    }

    @Override
    public String toString() {
        return nome;
    }
}

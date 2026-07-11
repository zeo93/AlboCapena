package com.marco.albocapena;

import java.io.Serializable;

/** Allegato di una pubblicazione. */
public class Attachment implements Serializable {

    /** true = documento principale (MC98), false = altro allegato (MC99). */
    public boolean principale;
    /** Indice di riga passato a MC98/MC99. */
    public int numRig;
    public String nome = "";
    public String formato = "";

    public Attachment(boolean principale, int numRig, String nome, String formato) {
        this.principale = principale;
        this.numRig = numRig;
        this.nome = nome;
        this.formato = formato;
    }
}

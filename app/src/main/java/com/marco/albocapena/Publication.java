package com.marco.albocapena;

import java.io.Serializable;

/** Una pubblicazione dell'albo pretorio (voce della lista). */
public class Publication implements Serializable {

    /** Indice di riga lato server (argomento NUMRIGA di MC02). */
    public int numRiga;
    public String numero = "";
    public String titolo = "";
    public String mittente = "";
    public String tipo = "";
    public String attoNumero = "";
    public String attoData = "";
    public String registroNumero = "";
    public String registroData = "";
    public String pubblicataDal = "";
    public String pubblicataAl = "";
}

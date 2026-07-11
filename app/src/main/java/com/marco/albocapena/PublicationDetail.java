package com.marco.albocapena;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Dettaglio completo di una pubblicazione (scheda MC02). */
public class PublicationDetail implements Serializable {

    public String numeroAnno = "";
    public String titolo = "";
    public String infoHtml = "";
    public String pubblicataDal = "";
    public String pubblicataAl = "";
    public List<Attachment> allegati = new ArrayList<>();
}

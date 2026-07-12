# Albo Capena

App Android per consultare l'**albo pretorio online del Comune di Capena (RM)**.

## Funzioni

- **Home** con tutte le pubblicazioni in ordine di pubblicazione (dalla più recente)
- Filtri rapidi **per tipo** (ordinanze, determinazioni, avvisi, concorsi, matrimoni, ...)
- **Ricerca** per titolo, tipo e intervallo di date di pubblicazione
- **Dettaglio** pubblicazione: mittente, tipo, numero atto, registro generale, periodo di pubblicazione
- **Allegati PDF** apribili direttamente dall'app
- **Notifiche**: controllo in background due volte al giorno con avviso per le nuove
  pubblicazioni, filtrabile per tipo dalla schermata Notifiche
- **Importanza**: ogni pubblicazione riceve un punteggio (peso del tipo + parole chiave
  nel titolo: divieti, chiusure, concorsi, contributi, ...) con badge Alta/Media sulle
  card e ordinamento opzionale per importanza
- **Aggiornamenti in-app**: l'app controlla le release di questo repository e propone il download della nuova versione

## Fonte dati

I dati sono letti in tempo reale dall'albo pretorio ufficiale su
`www.comune.capena.rm.it` (piattaforma eGov, modulo Messi notificatori).
L'app non ha un proprio server e non raccoglie alcun dato.

## Download

Scarica l'ultima versione dalla pagina
[Releases](https://github.com/zeo93/AlboCapena/releases/latest) (file `.apk`).

Alla prima installazione Android chiede di autorizzare l'installazione da origini
sconosciute; gli aggiornamenti successivi vengono proposti direttamente dall'app.

## Build

Progetto Android standard (AGP 8.11, Java 17):

```
gradle assembleRelease
```

L'APK firmato si trova in `app/build/outputs/apk/release/`.

> **Nota**: `app/release.keystore` è il keystore di firma: non va perso,
> altrimenti gli utenti dovranno disinstallare e reinstallare l'app.

## Versioning

Le release seguono il formato `vX.Y` (tag Git). Il controllo aggiornamenti
confronta `versionName` con il tag dell'ultima release GitHub e scarica l'asset
`.apk` allegato.

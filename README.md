# Plantminder

Plantminder è un'applicazione Android sviluppata come progetto universitario, per il corso di
Programmazione Mobile, che aiuta gli utenti nella gestione e nella cura del proprio giardino.

<div align="center">
  <img src="screenshots/lista-piante.png" width="200"/>
  <img src="screenshots/dettaglio-pianta.png" width="200"/>
  <img src="screenshots/analytics1.png" width="200"/>
</div>

## Descrizione

L'utente può costruire il proprio giardino scegliendo le piante da un catalogo, personalizzarle con
un nome e tenere traccia dello stato di annaffiatura di ciascuna, con indicatori visivi che
segnalano se una pianta è stata annaffiata di recente, se è in ritardo o se non è mai stata
annaffiata.

L'app invia inoltre notifiche push per ricordare le annaffiature e offre un piano Pro che sblocca
funzionalità aggiuntive, tra cui una sezione Analytics con statistiche dedicate al proprio giardino.

## Funzionalità principali

- **Autenticazione** via email/password o Google Sign-In (con Firebase Auth + Firebase UI)
- **Catalogo piante** con scheda dettagliata per ognuna
- **Giardino personale** con le piante aggiunte dall'utente, rinominabili ed eliminabili
- **Tracciamento delle annaffiature** con stato visivo (da annaffiare / annaffiata / in ritardo)
- **Profilo utente** con gestione della password e dell'account
- **Analytics** per il monitoraggio della salute del giardino

## Setup del progetto

1. Apri il progetto in Android Studio
2. Aggiungi il tuo file `google-services.json` per la configurazione di Firebase nella cartella `app/`
3. Sincronizza gradle e avvia l'app su emulatore o dispositivo fisico

**Nota:** senza progetto Firebase configurato, la registrazione e il login degli utenti non funzioneranno.
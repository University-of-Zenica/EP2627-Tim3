# AS2 arhitektura i sigurnost

## Arhitektura

Spring Boot aplikacija upravlja poslovnim dokumentom i zapisom razmjene. OpenAS2 je zaseban transportni servis: A uzima fajl iz outboxa, formira AS2 poruku i šalje je HTTP-om lokalnoj instanci B. B verifikuje potpis, dešifruje poruku i odlaže XML u inbox. B vraća MDN A-u. Bridge aplikacije prati direktorije i bilježi ishod u bazi; to je integracijski sloj aplikacije, a ne dio AS2 kriptografskog protokola.

```mermaid
flowchart LR
    UI[Spring Boot UI/API] --> DB[(H2: dokumenti i razmjene)]
    UI --> OUT[Partner A outbox]
    OUT --> OA[OpenAS2 A]
    OA -->|AS2: potpisano i AES-256 šifrirano| OB[OpenAS2 B]
    OB -->|provjera potpisa i dešifriranje| IN[Partner B inbox]
    OB -->|MDN sa disposition i MIC| OA
    OA --> MDN[Partner A MDN folder]
    OA --> SENT[Partner A sent/error]
    MDN --> BR[As2BridgeService]
    SENT --> BR
    IN --> BR
    BR --> DB
```

## Tok poruke A → B

1. Aplikacija validira dokument i piše XML-i s jedinstvenim imenom u Partner A outbox.
2. OpenAS2 poller pročita fajl i upari ga s partnerstvom `PartnerA-to-PartnerB`.
3. Pošiljalac računa SHA-256 potpis svojim privatnim ključem i šifrira sadržaj AES-256 ključem sesije, koji je zaštićen javnim certifikatom primaoca.
4. B koristi privatni ključ da dešifruje sesijski ključ i sadržaj, zatim provjerava potpis javnim certifikatom A. Neuspjela provjera treba završiti greškom, ne poslovnim prihvatanjem.
5. B odlaže primljeni payload u inbox i šalje MDN. MDN sadrži `Original-Message-ID`, `Disposition` i MIC (`Received-content-MIC`); potpisana MDN potvrda omogućava provjeru porijekla potvrde i integriteta primljene poruke.
6. A evidentira MDN i premješta izlaz u `sent` ili `error`. Aplikacijski bridge uparuje MDN sa razmjenom i ažurira status. Pozitivan `processed` potvrđuje AS2 obradu, ne poslovno odobrenje narudžbe/fakture.

Partneri moraju razmijeniti javne certifikate prije slanja. Privatni ključ ostaje u keystoreu vlasnika. Lokalni setup generiše testne certifikate u `openas2-setup/certs/`; taj folder je ignorisan u Git-u.

## Transport i TLS

AS2 potpis i šifriranje štite poruku na nivou aplikacije, uključujući poruku koja prolazi kroz HTTP. TLS štiti kanal između dva endpointa i autentifikuje server prema TLS certifikatu. Jedno ne zamjenjuje drugo. Primjeri i skripte u ovom repozitoriju slušaju na lokalnom HTTP-u (A 10080, B 10081; MDN A 10082, B 10083). **TLS nije konfigurisan niti demonstriran ovim setupom.** Za produkciju treba podesiti HTTPS receiver, TLS keystore i validaciju certifikata, kao i mrežnu zaštitu. HTTP portove ovog prototipa ne izlagati javnoj mreži.

## Ograničenja trenutnog prototipa

- Primjeri partnerstava zahtijevaju potpisani MDN (`signed-receipt-protocol=required`). Za svaki odbrambeni dokaz ipak sačuvati OpenAS2 log koji potvrđuje provjeru potpisa; konfiguracija sama nije dokaz izvršene provjere.
- Raniji lokalni test zabilježio je pozitivan MDN i SHA-256 MIC. To samo po sebi ne dokazuje AES-256 upotrebu ni uspješnu kriptografsku provjeru potpisa; za njih sačuvati OpenAS2 logove/tragove.
- Certifikati koje skripta napravi su lokalni testni certifikati sa rokom važenja 365 dana, nisu certifikati povjerljivog CA-a.
- Asinkroni MDN endpoint je uključen po OpenAS2 konfiguracijskom predlošku; demonstracijski partnership traži MDN, a protok treba potvrditi lokalnim tragom.

## Dijagram toka AS2 poruke

```mermaid
sequenceDiagram
    participant App as Spring Boot / Bridge
    participant A as OpenAS2 A
    participant B as OpenAS2 B
    participant Inbox as B inbox
    App->>A: XML u A outbox
    A->>A: SHA-256 potpis privatnim ključem A
    A->>A: AES-256 šifriranje za javni ključ B
    A->>B: AS2 poruka preko lokalnog HTTP-a
    B->>B: Dešifruj privatnim ključem B
    B->>B: Provjeri potpis javnim certifikatom A
    B->>Inbox: Sačuvaj XML
    B-->>A: MDN: Original-Message-ID, Disposition, MIC
    A->>App: MDN/sent/error direktorij
    App->>App: Upari poruku i ažuriraj status
```

## Odluka o TLS-u

Za lokalnu demonstraciju zadržan je HTTP na lokalnim portovima. AS2 konfiguracija predviđa potpisivanje i šifriranje sadržaja, dok TLS nije podešen. Za produkcijsko okruženje potrebno je uvesti HTTPS s provjerom certifikata, ograničiti mrežni pristup i prikupiti dokaze o provjeri potpisa i šifriranju iz OpenAS2 logova. Pozitivan MDN i MIC sami ne dokazuju sve kriptografske postavke.

Aplikacija čuva historiju pokušaja. Ponovno slanje dobija novi identifikator praćenja, dok stvarni AS2 Message-ID dodjeljuje OpenAS2 i aplikacija ga bilježi iz MDN-a. Lozinke i privatni ključevi ostaju u lokalnoj konfiguraciji.

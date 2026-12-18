# Dokaz AS2 potpisa, šifriranja i MDN-a

Ovaj dokument opisuje šta treba sačuvati za odbranu i kako povezati dokaz sa zapisom razmjene. OpenAS2 obavlja kriptografsku obradu; `As2BridgeService` preuzima sačuvani MDN, bilježi njegova polja i arhivira izvorni fajl.

## Zahtijevana konfiguracija

Primjeri partnerstava u `openas2-setup/partner-a/partnerships.xml.example` i `openas2-setup/partner-b/partnerships.xml.example` postavljaju SHA-256 potpis, AES-256 šifriranje i zahtijevaju potpisani MDN (`signed-receipt-protocol=required`). Partnerstvo primaoca odbija nepotpisane poruke.

Aktivne konfiguracije se lokalno generišu iz ovih primjera. Nakon njihove izmjene treba ponovo pokrenuti obje OpenAS2 instance. Privatni ključevi i aktivne konfiguracije ostaju izvan Gita.

## Fajlovi za dokaz

Za svaki novi testni dokument sačuvati sljedeće pod jedinstvenim ID-em testa, npr. `2026-12-18-NAR-0004`:

| Dokaz | Lokacija / izvor | Šta potvrđuje |
|---|---|---|
| AS2 HTTP snimak (`.pcapng`) | Wireshark, loopback, TCP port `10081` za A → B | HTTP tijelo sadrži AS2 MIME omotnicu (`application/pkcs7-mime`, `smime-type=enveloped-data`), a ne čitljiv XML payload |
| OpenAS2 Partner A log | `<OPENAS2_ROOT>/PartnerA/logs/log-YYYYMMDD.txt` | Message-ID, uspješno slanje i prijem MDN-a |
| OpenAS2 Partner B log | `<OPENAS2_ROOT>/PartnerB/logs/log-YYYYMMDD.txt` | Prijem poruke, provjeru potpisa, dešifriranje i slanje MDN-a |
| Sirovi MDN | Početni Partner A `mdn` folder; nakon obrade u `AS2_MDN_PROCESSED` | MIME sadržaj potpisane potvrde, `Original-Message-ID`, `Disposition` i MIC |
| Zapis razmjene | Tabela `RAZMJENE` u H2 konzoli | ID razmjene, status, vrijeme MDN-a, disposition, MIC i SHA-256 fingerprint MDN fajla |

OpenAS2 piše MDN u MDN folder Partnera A iz aktivne konfiguracije. Podrazumijevana aplikacijska putanja je `openas2-work/partnerA/data/PartnerA_OID-PartnerB_OID/mdn`; putanju treba uskladiti s lokalnim `config.xml`. Bridge zatim čuva bajtove fajla u `openas2-work/partnerA/processed/mdn/`. Ponovljeni fajl se premješta u podfolder `duplicates` bez ponovne izmjene razmjene. Originalni fajl se ne preformatira.

Sačuvati dokaze lokalno, izvan repozitorija, npr. u `C:\OpenAS2\Dokazi\<ID-testa>\`. U Git se ne dodaju privatni ključevi, keystorei, aktivne konfiguracije, lokalne baze ni sirovi poslovni dokumenti. Za provjeru lokalnog MDN fajla zabilježiti njegov sažetak:

```powershell
Get-FileHash '<putanja-do-arhiviranog-MDN-fajla>' -Algorithm SHA256
```

Rezultat treba odgovarati polju `MDN_FINGERPRINT` na zapisu razmjene. Aplikacija koristi taj SHA-256 fingerprint da ne obradi isti MDN dvaput.

## Postupak provjere

1. Pokrenuti Partner A, Partner B i Spring Boot aplikaciju sa putanjama iz `docs/as2-integracija.md`.
2. Poslati jedan jedinstven testni XML. Sačekati da se pojavi u Partner B inboxu i da Partner A primi MDN.
3. U Wiresharku sačuvati loopback saobraćaj na portu `10081`; otvoriti AS2 HTTP zahtjev i potvrditi MIME tip šifrirane PKCS#7 omotnice. XML payload u tom tijelu ne treba biti čitljiv prije dešifriranja.
4. U logu Partnera B pronaći zapise za isti Message-ID koji pokazuju uspješnu provjeru potpisa i dešifriranje. U logu Partnera A pronaći odgovor Partnera B i `processed` MDN.
5. Sačuvati sirovi MDN prije i nakon premještanja. Provjeriti da sadrži `Original-Message-ID`, `Disposition` i `Received-content-MIC`, te da se Message-ID podudara sa razmjenom.
6. Provjeriti zapis u `/razmjene` ili H2 konzoli: status `POTVRDJENO_MDN`, vrijeme MDN-a, `processed` disposition, SHA-256 MIC i fingerprint.
7. Kopirati oba OpenAS2 loga, `.pcapng`, arhivirani MDN i snimak zapisa u lokalni folder dokaza. U tabelu ispod upisati putanje, vrijeme testa i ID razmjene.

## Evidencija izvršavanja

U repozitoriju je već zabilježen pozitivan A → B tok od 17.12.2026: tri dokumenta dobila su status `POTVRDJENO_MDN`, `processed` disposition i SHA-256 MIC. Ti rezultati su navedeni u [planu testiranja](03-testiranje-evaluacija.md).

Lokalno je sačuvan i sirovi MDN za test `7001-1` od 05.12.2026. MIME zaglavlje je `multipart/signed` sa `protocol="application/pkcs7-signature"` i `micalg=sha-256`; MDN sadrži `processed` disposition i SHA-256 MIC. Partner A log bilježi uspješan prijem MDN-a, a Partner B log slanje MDN-a. SHA-256 fingerprint sirovog MDN-a je `2EBA67D471B50FFB6D9BCB4E0F0ADC0F7687D2800BA9B555A27A71CBF8746A8C`.

Sirovi MDN i oba OpenAS2 loga nalaze se na računaru u `C:\OpenAS2\Dokazi\AS2-20261205-7001\`. Oni dokazuju stvarno potpisani MDN i uspješan tok. U tom ranijem testu zahtjev za potpisani MDN bio je `optional`; nove verzionisane partnership postavke sada ga zahtijevaju.

| ID testa | Datum/vrijeme | Tracking ID / Message-ID | SHA-256 sirovog MDN-a | Snimak i logovi | Ishod provjere potpisa i šifriranja |
|---|---|---|---|---|---|
| `7001-1` | 05.12.2026. | `PartnerA-PartnerB-7001-1.xml` / `<20261205212401+0100-073-PartnerA_OID_PartnerB_OID_null>` | `2EBA67D471B50FFB6D9BCB4E0F0ADC0F7687D2800BA9B555A27A71CBF8746A8C` | `C:\OpenAS2\Dokazi\AS2-20261205-7001\` | Sirovi MDN je `multipart/signed` / SHA-256; AES-256 je postavljen u testnom partnershipu. Saobraćajna omotnica nije bila sačuvana kao PCAP. |

Za potpunu demonstraciju omotnice sačuvati Wireshark `.pcapng` snimak lokalnog TCP porta `10081` tokom novog A → B testa; u njemu provjeriti MIME tip `application/pkcs7-mime` i `smime-type=enveloped-data`. Trenutni sačuvani artefakti dokazuju potpisani MDN i njegov MIC, ali ne sadrže PCAP fajl. Lokalni HTTP služi samo za demonstraciju; TLS nije konfigurisan.

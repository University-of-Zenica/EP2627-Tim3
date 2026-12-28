# Katalog AS2 grešaka, validacija i HTTPS/TLS odluka

## 1. Evidencija grešaka u bazi i prikaz u korisničkom interfejsu

Svaka neuspješna AS2 razmjena evidentira se u tabeli `razmjene` kroz tri namjenske kolone:
- `kod_greske` (`VARCHAR(64)`) – mašinski čitljiv kod greške,
- `opis_greske` (`VARCHAR(1000)`) – razumljiva korisnička poruka na bosanskom jeziku,
- `vrijeme_greske` (`TIMESTAMP`) – tačno vrijeme evidentiranja greške.

Status dokumenta se automatski sinhronizuje sa statusom zadnje razmjene (`ODBIJENO`, `GRESKA` ili `ISTEKLO`). Na ekranu detalja dokumenta (`/dokumenti/{id}`) prikazuje se izdvojeni blok sa kodom, vremenom i opisom zadnje greške te puna historija pokušaja, a na ekranu razmjena (`/razmjene`) greške su vidljive u posebnoj koloni bez prikaza sirovog XML-a ili stack tracea. Nakon ispravke uzroka korisnik može pokrenuti novi pokušaj slanja istog dokumenta.

## 2. Tabela mapiranja AS2 grešaka

| Kod greške | Izvor detekcije | Status razmjene | Tehnički uzrok / okidač | Korisnička poruka u aplikaciji |
|---|---|---|---|---|
| `AS2_POTVRDA_POTPIS` | Negativan MDN | `ODBIJENO` | `processed/error: authentication-failed`, greška potpisa ili certifikata pošiljaoca | Provjera digitalnog potpisa ili certifikata pošiljaoca nije uspjela. Provjerite da li Partner B ima važeći javni certifikat Partnera A. |
| `AS2_DEKRIPCIJA` | Negativan MDN | `ODBIJENO` | `processed/error: decryption-failed` | Primalac nije uspio dešifrirati poruku. Provjerite da li Partner A šifrira poruku ispravnim javnim certifikatom Partnera B. |
| `AS2_INTEGRITET` | Negativan MDN | `ODBIJENO` | `processed/error: integrity-check-failed` ili neusklađen MIC | Provjera integriteta poruke (MIC sažetak) nije uspjela. Sadržaj poruke je izmijenjen ili oštećen tokom prenosa. |
| `AS2_NEDOVOLJNA_SIGURNOST` | Negativan MDN | `ODBIJENO` | `insufficient-message-security` ili nepotpisana poruka | Poruka ne ispunjava sigurnosne zahtjeve primaoca (zahtijevan je digitalni potpis i/ili šifriranje). |
| `AS2_NEPOZNAT_PARTNER` | Negativan MDN ili `error` folder | `ODBIJENO` / `GRESKA` | Nepoznat `AS2-From` / `AS2-To` ili neusaglašen `partnerships.xml` | Primalac ne prepoznaje AS2 identifikator ili partnerstvo nije ispravno konfigurisano. |
| `AS2_OBRADA_PRIMAOCA` | Negativan MDN | `ODBIJENO` | `unexpected-processing-error` na strani Partnera B | Došlo je do greške pri obradi poruke kod Partnera B. Provjerite OpenAS2 logove primaoca. |
| `AS2_MDN_ODBIJENO` | Negativan MDN | `ODBIJENO` | Ostale negativne MDN dispozicije | Partner B je odbio poruku i vratio negativnu MDN potvrdu (`<disposition>`). |
| `AS2_PARTNER_NEDOSTUPAN` | `outbox/error` folder | `GRESKA` | `ConnectException`, `Connection refused`, timeout, `UnknownHostException` | Partner B nije dostupan (veza je odbijena ili istekla). Provjerite da li je OpenAS2 instanca Partnera B pokrenuta na portu 10081. |
| `AS2_CERTIFIKAT_GRESKA` | `outbox/error` folder | `GRESKA` | Greška keystorea, certifikata, ključa ili CMS sloja | Greška u certifikatu ili ključu tokom AS2 obrade. Provjerite PKCS#12 keystore i razmijenjene javne certifikate oba partnera. |
| `AS2_SLANJE_NEUSPJESNO` | `outbox/error` folder | `GRESKA` | OpenAS2 poller premjestio XML fajl u `outbox/error` bez dodatnog teksta greške | OpenAS2 nije uspio isporučiti dokument `<fajl>` i premjestio ga je u error folder. Provjerite da li je Partner B pokrenut te jesu li certifikati i `partnerships.xml` usklađeni. |
| `AS2_ERROR_FOLDER` | `outbox/error` folder | `GRESKA` | Prazan fajl u `outbox/error` folderu | OpenAS2 nije uspio isporučiti poruku i premjestio je fajl u error folder. Provjerite dostupnost Partnera B i OpenAS2 logove. |
| `AS2_TEHNICKA_GRESKA` | `outbox/error` folder | `GRESKA` | Ostali tekstualni zapisi greške u `outbox/error` | OpenAS2 je prijavio tehničku grešku: `<skraćeni opis>`. |
| `AS2_MDN_ISTEKLO` | Periodična provjera (`As2BridgeService`) | `ISTEKLO` | Razmjena u statusu `POSLANO` duže od `as2.mdn-timeout-seconds` (zadano `120 s`) | MDN potvrda prijema nije stigla u predviđenom roku (`120 s`). Provjerite da li je Partner B pokrenut i dostupan. |

### Aplikacijske validacije prije predaje u OpenAS2 outbox
Prije kreiranja dokumenta i prije svakog slanja (`As2OutboundService`) provjeravaju se i blokiraju:
- obavezna polja zaglavlja, jedinstvenost i dozvoljeni format broja dokumenta (`^[A-Za-z0-9 ._/-]+$`),
- ISO kod valute (automatska normalizacija na velika slova i provjera `^[A-Z]{3}$`),
- različitost pošiljaoca i primaoca te usklađenost njihovih AS2 identifikatora sa aktivnim partnerstvom (`PartnerA_OID` -> `PartnerB_OID`),
- minimalno jedna stavka, pozitivna količina (`1..1.000.000`) i jedinična cijena (`0.01..99.999.999,99`),
- validnost generisanog XML dokumenta prema `poslovni-dokument.xsd` šemi,
- zabrana ponovnog slanja dokumenta koji je već `POSLANO` ili `POTVRDJENO_MDN`.

## 3. Arhitektonska odluka za transportni sloj (HTTP u lokalnom okruženju vs. HTTPS/TLS u produkciji)

**Odluka:** U lokalnom razvojnom i demonstracionom okruženju (obje OpenAS2 instance na `localhost`, portovi `10080` i `10081`) zadržava se transport preko HTTP-a uz obaveznu **AS2 sigurnost na nivou poruke (S/MIME)**, dok se za produkcijsku primjenu definiše obavezan **HTTPS/TLS 1.2/1.3** sloj.

**Obrazloženje:**
1. **Sigurnost poruke već je ispunjena na AS2 (S/MIME) nivou:** Svaki poslovni XML dokument je digitalno potpisan (`SHA-256` + RSA-2048 privatnim ključem Partnera A), šifriran javnim certifikatom Partnera B, a prijem se potvrđuje digitalno potpisanim MDN-om koji sadrži MIC sažetak originalnog dokumenta. Time su povjerljivost sadržaja, integritet, autentifikacija partnera i neporecivost garantovani nezavisno od transportnog sloja.
2. **Reproducibilnost i dijagnostika u akademskom prototipu:** Lokalni OpenAS2 na `localhost` sa samopotpisanim certifikatima na HTTP transportu eliminiše probleme sa lokalnim TLS truststoreom na različitim radnim stanicama članova tima i omogućava čistu analizu AS2 zaglavlja i S/MIME omotnice tokom testiranja i odbrane.
3. **Šta HTTPS/TLS dodatno štiti u produkciji:** Sam S/MIME ne skriva AS2 HTTP zaglavlja (`AS2-From`, `AS2-To`, `Message-ID`) niti štiti od analize saobraćaja na javnoj mreži. U produkcijskom okruženju potrebno je:
   - aktivirati HTTPS prijemnik u OpenAS2 ili postaviti reverse proxy (npr. Nginx / HAProxy) sa **TLS 1.2/1.3** i certifikatom izdatim od pouzdanog CA tijela (npr. Let's Encrypt ili komercijalni OV certifikat),
   - za web aplikaciju (`Spring Boot`) omogućiti HTTPS na ulaznom proxyju i ograničiti pristup H2/produkcijskoj bazi na internu mrežu,
   - opciono uključiti obostranu TLS autentifikaciju (mTLS) za dodatnu zaštitu endpointa od neovlaštenih zahtjeva.

## 4. Ponovljivi drugi scenario za odbranu (simulacija greške i povratak)

Za demonstraciju obrade grešaka na odbrani pripremljena je PowerShell skripta `openas2-setup/scripts/demo-greska-certifikat.ps1` koja čuva čistu kopiju konfiguracije Partnera B u lokalnom backup folderu (`C:\OpenAS2\demo-backup-clean`, van Git repozitorija) i omogućava čist povratak jednim pozivom.

1. **Aktivacija greške (pogrešan certifikat):**
   ```powershell
   ./openas2-setup/scripts/demo-greska-certifikat.ps1 -Akcija PokreniGresku -Scenario PogresanCertifikat -Root "C:\OpenAS2"
   ```
   *(Alternativno za nepoznatog partnera: `-Scenario NepoznatPartner`.)*
2. **Restart Partnera B:** zaustaviti `PartnerB` (`Ctrl+C`) i ponovo pokrenuti `start-partner-b.bat` kako bi OpenAS2 učitao izmijenjeni keystore.
3. **Slanje dokumenta iz web aplikacije:** kreirati ili odabrati dokument i kliknuti **Pošalji putem AS2**. Partner B odbija potpis i vraća negativan MDN (`processed/error: authentication-failed`), a aplikacija prikazuje status **Odbijeno**, kod `AS2_POTVRDA_POTPIS`, opis greške i vrijeme.
4. **Povratak u čisto stanje:**
   ```powershell
   ./openas2-setup/scripts/demo-greska-certifikat.ps1 -Akcija VratiCisto -Root "C:\OpenAS2"
   ```
   Nakon restarta Partnera B, ponovno slanje istog dokumenta prolazi i prelazi u status **Potvrđeno (MDN)**.
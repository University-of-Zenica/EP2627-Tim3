# Checklista rotacije

Ovu checklistu popunjava član koji je test zaista pokrenuo. Ne označavati korake kao uspješne na osnovu planirane ili automatizovane provjere druge osobe.

## Anesova forma — provjera Lamije i Inasa

Svaki tester popunjava svoj zapis:

| Polje | Vrijednost |
|---|---|
| Tester |  |
| Datum i vrijeme |  |
| OS / browser |  |
| Commit aplikacije |  |
| Rezultat | Nije izvršeno |
| Dokaz (screenshot/log) |  |
| Problem i koraci za ponavljanje |  |

- [ ] Otvoriti formu za novi dokument.
- [ ] Kreirati narudžbu s više stavki i provjeriti izračun ukupnog iznosa.
- [ ] Kreirati fakturu s više stavki i provjeriti generisani XML i XSD validaciju.
- [ ] Pokušati poslati formu bez obaveznih polja i potvrditi poruke validacije.
- [ ] Unijeti neispravan datum, količinu ili cijenu; provjeriti da dokument nije sačuvan.
- [ ] Ponoviti broj postojećeg dokumenta i potvrditi da je duplikat odbijen.
- [ ] Provjeriti da detalj prikazuje partnera, stavke, XML i historiju statusa.

## OpenAS2 setup — provjera Anesa i Lamije na vlastitim računarima

Svaki član popunjava zaseban zapis. Napraviti sigurnosnu kopiju lokalne konfiguracije prije setupa; ne commitovati lokalni `config.xml`, `partnerships.xml`, keystore, lozinke ni logove s tajnama.

| Polje | Vrijednost |
|---|---|
| Tester |  |
| Datum i vrijeme |  |
| OS / JDK |  |
| OpenAS2 verzija |  |
| Putanje A / B |  |
| Rezultat setupa | Nije izvršeno |
| Rezultat pokretanja A / B | Nije izvršeno |
| Rezultat slanja i MDN-a | Nije izvršeno |
| Problem i koraci za ponavljanje |  |

- [ ] Provjeriti da je OpenAS2 raspakovan u dvije instance s `bin/` i `lib/`.
- [ ] Pokrenuti `scripts/generate-certs.ps1` (ili `scripts/generate-certs.sh`) za oba partnera, unijeti lokalnu testnu lozinku i provjeriti da je javni certifikat razmijenjen.
- [ ] Pokrenuti `scripts/start-partner-a.bat` i `scripts/start-partner-b.bat` (ili odgovarajuće `.sh` fajlove) u odvojenim terminalima.
- [ ] Poslati jedinstveni XML iz A outboxa i provjeriti prijem u B inboxu i MDN kod A.
- [ ] Zabilježiti korištene komande, portove, stvarni ishod i sanitizovan dokaz.
- [ ] Zabilježiti tačne skripte iz `openas2-setup/scripts/` i njihove izlaze.

Pokretanje skripte na ovom računaru ne potvrđuje da radi na računarima ostalih članova. Rezultat svakog člana ostaje „Nije izvršeno“ dok ga taj član ne unese.

### Lamija — lokalni smoke test (11.12.2026.)

| Polje | Vrijednost |
|---|---|
| Tester | Lamija |
| Datum i vrijeme | 11.12.2026., oko 00:02 |
| OS / JDK | Windows; JDK 27.0.1 |
| OpenAS2 verzija | 4.15.0 |
| Putanje A / B | Privremene kopije u `%TEMP%` (portovi 11080–11083 da se ne diraju aktivne instance) |
| Rezultat setupa | Prošlo na izolovanim kopijama; certifikati i lokalna konfiguracija generisani |
| Rezultat pokretanja A / B | A i B su se pokrenuli |
| Rezultat slanja i MDN-a | XML je stigao u B inbox; A je zabilježio uspješan pozitivni MDN |
| Problem i koraci za ponavljanje | Kopija nije imala inicijalizovanu OpenAS2 tracking bazu, pa je `DbTrackingModule` prijavio nedostajuću tabelu `MSG_METADATA`. Transport i MDN su ipak uspjeli. Ponoviti sa instalacijskim folderima koji imaju inicijalizovanu bazu. |

Ovaj smoke test je izvršen u privremenim kopijama kako postojeće aktivne instance i njihove konfiguracije ne bi bile mijenjane. Ne potvrđuje pokretanje na računarima Anesa i Inasa.

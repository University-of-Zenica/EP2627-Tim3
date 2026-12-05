# Povezivanje aplikacije i OpenAS2

Aplikacija i OpenAS2 komuniciraju preko filesystema. Spring servis zapisuje XML u A outbox, a periodični bridge čita `sent`, MDN i `error` foldere, ažurira `Razmjena` i arhivira obrađene MDN/error fajlove u odvojene aplikacijske processed foldere. Iz B inboxa uvozi primljeni XML u bazu. Poll interval i rok čekanja na MDN podešavaju se kroz `AS2_POLL_INTERVAL_MS` i `AS2_MDN_TIMEOUT_SECONDS`.

## Putanje

Podrazumijevane putanje su razvojni folderi relativni na root projekta. Za stvarne instance postaviti varijable okruženja prije pokretanja aplikacije. Primjer za Windows instalaciju opisanu u `openas2-setup/README.md`:

```powershell
$env:AS2_OUTBOX = 'C:\OpenAS2\PartnerA\data\outbox\PartnerB_OID'
$env:AS2_SENT = 'C:\OpenAS2\PartnerA\data\sent'
$env:AS2_MDN = 'C:\OpenAS2\PartnerA\data\PartnerA_OID-PartnerB_OID\mdn'
$env:AS2_ERROR = 'C:\OpenAS2\PartnerA\data\outbox\error'
$env:AS2_PROCESSED = 'C:\OpenAS2\PartnerA\data\app-processed'
$env:AS2_MDN_PROCESSED = 'C:\OpenAS2\PartnerA\data\app-processed\mdn'
$env:AS2_ERROR_PROCESSED = 'C:\OpenAS2\PartnerA\data\app-processed\error'
$env:AS2_PARTNER_B_INBOX = 'C:\OpenAS2\PartnerB\data\PartnerA_OID-PartnerB_OID\inbox'
$env:AS2_PARTNER_A_ID = 'PartnerA_OID'
./mvnw.cmd spring-boot:run
```

Provjeriti stvarne putanje `sent` i `error` u lokalnom `config.xml`; razlikuju se između OpenAS2 instalacija. Navedene putanje su primjeri, a lokalne konfiguracije i certifikati se ne commit-uju.

## Slanje i uparivanje

`POST /api/dokumenti/{id}/posalji` šalje XML sadržaj sačuvan u dokumentu. Aplikacija kreira ime `PartnerA-PartnerB-{dokumentId}-{pokušaj}.xml`, piše privremenu `.part` datoteku i atomski je premješta u outbox. U bazu se snime tracking ID, vrijeme slanja, pokušaj i status `POSLANO`.

Bridge prati sent folder i označi kada je OpenAS2 preuzeo datoteku. MDN uparuje prema tracking ID-u iz imena fajla ili prema poznatom AS2 Message-ID-u. Ako MDN ime ne sadrži tracking ID, a `Original-Message-ID` još nije poznat, MDN se uparuje samo kada postoji tačno jedna razmjena koja čeka MDN. Zato je trenutno dozvoljena najviše jedna neriješena poruka istovremeno. Disposition `processed` postavlja `POTVRDJENO_MDN`; drugi disposition postavlja `ODBIJENO`. MIC i Original-Message-ID se čuvaju uz razmjenu.

Fajl iz error foldera postavlja status `GRESKA`. Ako MDN ne stigne do podešenog roka, status postaje `ISTEKLO`. Obrađeni MDN i error fajlovi se premještaju u zasebne aplikacijske processed foldere.

## Primljeni dokumenti

Bridge uvozi XML fajlove iz Partner B inboxa i sprečava duplikate na osnovu relativne putanje. Trenutno provjerava da li je XML dobro formiran, ali ga ne validira prema XSD-u. Lista i detalj dostupni su na `/primljeno`. Potpis i šifriranje treba potvrditi u OpenAS2 logovima; aplikacija te podatke ne zaključuje iz XML fajla.

## Pozivanje endpointa

Koristiti ID postojećeg dokumenta koji ima generisan XML sadržaj:

```powershell
Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/dokumenti/7001/posalji'
```

`7001` je ID testnog dokumenta na ovom računaru; u drugoj bazi zamijeniti ga ID-em postojećeg dokumenta koji ima XML sadržaj. Rezultat slanja i MDN status vide se na `/razmjene`. Stvarni OpenAS2 round-trip zahtijeva pokrenute instance A/B, odgovarajuće certifikate i putanje iznad.

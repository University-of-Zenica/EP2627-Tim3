# OpenAS2 lokalni setup

Setup koristi Inasove skripte u `scripts/` i dva OpenAS2 4.15 foldera. Potrebni su JDK s `keytool`, OpenAS2 raspakovan s `bin/` i `lib/` unutar `PartnerA` i `PartnerB`, te slobodni lokalni portovi 10080–10083.

## Windows PowerShell

Pokrenuti iz korijena repozitorija. Podrazumijevana lokacija instalacija je `C:\OpenAS2`; drugi root se može predati kroz `-Root`.

```powershell
./openas2-setup/scripts/generate-certs.ps1 -Root C:/OpenAS2
```

Unijeti istu testnu lozinku za oba keystorea: 6–64 slova, brojeva, tačaka, crtica ili donjih crta. Skripta pravi certifikate, uvozi javni certifikat partnera u drugi keystore i postavlja `config.xml` i `partnerships.xml` iz verzionisanih `.example` fajlova. Postojeće konfiguracije i certifikati se prije zamjene kopiraju u `backup-before-cert-setup-*` unutar OpenAS2 roota.

U odvojenim terminalima pokrenuti instance:

```powershell
./openas2-setup/scripts/start-partner-a.bat C:/OpenAS2
./openas2-setup/scripts/start-partner-b.bat C:/OpenAS2
```

## Linux/macOS Bash

```sh
bash ./openas2-setup/scripts/generate-certs.sh /opt/openas2
```

Pokrenuti A i B u odvojenim terminalima:

```sh
bash ./openas2-setup/scripts/start-partner-a.sh /opt/openas2
bash ./openas2-setup/scripts/start-partner-b.sh /opt/openas2
```

## Portovi i test

| Postavka | Partner A | Partner B |
|---|---:|---:|
| AS2 ID / key alias | `PartnerA_OID` / `partnera` | `PartnerB_OID` / `partnerb` |
| AS2 HTTP | 10080 | 10081 |
| MDN HTTP | 10082 | 10083 |
| Tracking DB TCP | isključen | isključen |

Za A → B test kopirati jedinstveni XML u `PartnerA/data/outbox/PartnerB_OID/`. Provjeriti XML u `PartnerB/data/PartnerA_OID-PartnerB_OID/inbox/` i MDN u odgovarajućem A `mdn/` folderu. Zabilježiti `Original-Message-ID`, `Disposition` i MIC. Pozitivan MDN znači tehnički prijem, ne poslovno odobrenje.

AS2 partnerstva koriste SHA-256 potpis i AES-256 šifriranje. Lokalni prototip koristi HTTP; TLS nije konfigurisan i portove ne treba izlagati javnoj mreži.

Konfiguracijski primjeri nemaju stvarne lozinke. Privatni ključevi, keystorei, aktivni `config.xml` / `partnerships.xml` i lokalni backupi ne pripadaju u Git.

# Sigurna razmjena narudÅ¾bi i faktura

Java web aplikacija za evidenciju poslovnih dokumenata i razmjenu preko AS2 protokola. Ciljna integracija koristi OpenAS2; trenutno dostupni dio repozitorija sadrÅ¾i Spring Boot poÄetnu aplikaciju, H2/JPA i pregled evidencije razmjena.

## Projektni tim

- **Anes Kubat** (predstavnik tima)
- **Inas Karahmet**
- **Lamija MehiÄ‡**

## Arhitektura

- Java i Spring Boot aplikacija pruÅ¾a web interfejs preko Thymeleaf predloÅ¾aka.
- Spring Data JPA Äuva dokumente, partnere i pokuÅ¡aje razmjene u H2 bazi.
- OpenAS2 instance A i B sluÅ¾e za AS2 transport; lokalna konfiguracija i ruÄni prototip opisani su u [`openas2-setup/README.md`](openas2-setup/README.md).
- Pregled razmjena je dostupan na `/razmjene`; filteri obuhvataju status, tip dokumenta, partnera i datum slanja.

## Verzije i pokretanje aplikacije

Projekat je podešen na Java 21 i Spring Boot 4.2.0 u `pom.xml`. Koristite kompatibilni JDK i Maven Wrapper:

```powershell
./mvnw.cmd spring-boot:run
```

Na Linuxu/macOS-u:

```sh
./mvnw spring-boot:run
```

Otvorite `http://localhost:8080/` ili `http://localhost:8080/razmjene`. H2 konzola, ako je ukljuÄena konfiguracijom, dostupna je na `http://localhost:8080/h2-console`.

## OpenAS2 demo

Repozitorij sadrÅ¾i primjere partnerstva bez lozinki i dokumentovan ruÄni prototip. Za preduslove, portove, lokalne putanje, pokretanje instanci i A â†’ B test pogledati [`openas2-setup/README.md`](openas2-setup/README.md). Privatne kljuÄeve, keystore fajlove i lozinke pripremiti lokalno i nikad ih ne commitovati.

Trenutni OpenAS2 demo je ruÄni i izolovan od web aplikacije: XML se kopira u outbox, a prijem i MDN se provjeravaju u folderima i logovima. Aplikacijski bridge koji bi automatski obraÄ‘ivao te foldere joÅ¡ nije implementiran.

Za ponovnu demonstraciju koristiti novi jedinstveni naziv/ID poruke i oÄistiti prethodne testne fajlove iz lokalnih outbox/inbox/MDN foldera prema uputama u OpenAS2 README-u. Automatizovana reset skripta vielÃ¤ treba dodati.

## UobiÄajeni problemi

- **Aplikacija se ne pokreÄ‡e:** provjeriti aktivni JDK (`java -version`) i Maven Wrapper.
- **Port 8080 je zauzet:** osloboditi port ili postaviti `server.port` u lokalnoj konfiguraciji.
- **Razmjene su prazne:** H2 baza je nova i poÄetni podaci joÅ¡ nisu dodani; pregled prikazuje zapise koji postoje u bazi.
- **OpenAS2 veza nije dostupna:** provjeriti da su obje instance pokrenute, AS2 ID-jevi i certifikati usklaÄ‘eni, te da su outbox/inbox putanje dostupne; pogledati troubleshooting u OpenAS2 README-u.

## Dokumentacija

- [Plan testiranja i evidencija rezultata](docs/03-testiranje-evaluacija.md)

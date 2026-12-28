# Skica PPT slajdova

## 1. Poslovni problem

- Ručno slanje narudžbi i faktura otežava praćenje prijema.
- Greške pri unosu i nedostatak evidencije usporavaju obradu.
- Cilj je sigurna, pratljiva razmjena XML dokumenata.

## 2. Rješenje i koristi

- Spring Boot validira dokument i generiše XML.
- OpenAS2 prenosi potpisanu i šifriranu poruku između partnera.
- MDN i historija pokušaja omogućavaju provjeru tehničkog prijema.
- Filteri, preuzimanje XML-a i ponovno slanje olakšavaju rad korisnika.

## 3. Arhitektura

- Prikazati web interfejs, Spring Boot, H2 i OpenAS2 A/B.
- Strelicama označiti outbox, mrežni prijenos, inbox i povratni MDN.
- Objasniti periodično praćenje direktorija i ažuriranje statusa.

## 4. AS2 i sigurnost

- Potpis pruža provjeru autentičnosti i integriteta, a šifriranje štiti sadržaj.
- MDN sadrži identifikator originalne poruke, disposition i MIC.
- Lokalni demo koristi HTTP. TLS je potreban za zaštitu transportnog kanala u produkciji.
- Privatni ključevi i lozinke ostaju izvan Git repozitorija.

## 5. Testiranje i evaluacija

- Pokazati validan dokument, slanje, MDN i prijem kod B.
- Demonstrirati neuspješan pokušaj i ponovno slanje kada je okruženje spremno.
- Prikazati filtere, brojače i preuzimanje XML-a.
- Navesti rezultate Maven testova i odvojeno rezultate živog testa s datumom.

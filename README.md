# Instrukcja

Każdy moduł jest pakietem w projekcie `pl.lodz.p.io.backend`. Pakiet `event` grupuje wszystkie moduły związane 
z wydarzeniami. Dodatkowo, pakiet `common` zawiera abstrakcyjne klasy używane w każdym module i globalne konfiguracje do Spring Boot.
```
src
└───main
    └───java
        └───pl
            └───lodz
                └───p
                    └───io
                        └───backend
                            ├───common
                            ├───event
                            │   ├───attendance
                            │   ├───filter
                            │   ├───management
                            │   ├───registration
                            │   ├───schedule
                            │   └───ticket
                            ├───identity_provider
                            ├───notification
                            └───site_administration
```

Projekt testowy zorganizowany jest w taki sam sposób. Klasy testowe warstwy REST powinny dziedziczyć po `BaseIntegrationTests`

## Struktura modułu

W module należy wyznaczyć klasy/interfejsy `Service`, warstwę `REST` i jeśli potrzebne `Repository`. Warstwa repozytorium powinna być prywatna dla modułu - inne moduły korzystają tylko z klas serwisowych i REST.

## Wymagania do uruchomienia

Zarówno do testów jak i uruchomienia aplikacji wymagany jest **Docker**. Uruchomienie aplikacji powoduje uruchomienie kontenerów 
zdefiniowanych w pliku [compose.yaml](compose.yaml), a uruchomienie testów - kontenerów Testcontainers.

## Praca w repozytorium

W repozytorium obowiązuje Git Flow. Każdy zespół pracuje na swoim branchu, z którego *działające* zmiany 
(zwykle takie, które są potrzebne innym modułom) wypycha do `develop`.
Ze swoich gałęzi można robić rebase na `develop`, albo merge z `develop` do modułu. 
Zawartość gałęzi `main` jest budowana jako obraz dockerowy, który później jest wdrażany na serwer.

```
main
└───develop
    ├───module1
    ├───module2
    ...
    └───module9
```


## Local test setup

This snapshot excludes the original JWT key pairs. Generate disposable Ed25519 keys for the test profile from the repository root before running the ticket tests.

```sh
openssl genpkey -algorithm ED25519 -out src/test/resources/ticket-jwt-test-private.pem
openssl pkey -in src/test/resources/ticket-jwt-test-private.pem -pubout -out src/test/resources/ticket-jwt-test-public.pem
```

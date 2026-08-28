# KMP Server-Driven UI POC

A deliberately small Server-Driven UI proof of concept. KMP owns networking, models, event/action policy, renderer selection and navigation decisions. Android owns Compose rendering and execution of navigation. The KMP runtime treats each renderer's `viewConfig` as opaque JSON.

## Architecture

- `backend`: Ktor REST API with hardcoded screens, CEP and coupon data.
- `shared`: KMP runtime, Ktor client, domain models and platform ports. It has no Android or Compose API.
- `android-viewbuilder-v1`: interprets schema V1 (`title` + `fields`).
- `android-viewbuilder-v2`: interprets schema V2 (`layout` + `children`).
- `android-navigation`: maps KMP `Push`, `Replace`, `Pop`, and `Close` commands to an Android navigator.
- `android-app`: Android composition root and Navigation Compose host.

Events flow from a ViewBuilder to `SduiRuntime`; builders never navigate or call the network. CEP uses `LATEST_WINS`, while coupon validation uses `DROP_IF_RUNNING`. Both expose `Loading`, `Success`, and `Error` back through `ViewBuilder.update`.

## Prerequisites

- JDK 21
- Docker with Compose
- Android Studio and Android SDK 36

## Backend

```bash
docker compose up --build
curl http://localhost:8080/health
```

The REST API is served at `http://localhost:8080`. Stop it with `docker compose down`.

## Build and test

```bash
./gradlew build
./gradlew :backend:test :shared:allTests :android-app:testDebugUnitTest
docker compose build
```

## Android

Start the backend first, then run `android-app` from Android Studio or install the debug APK. The Android emulator reaches the host at `http://10.0.2.2:8080`. A physical device must use the development machine's LAN IP (and may require firewall configuration); adjust the base URL in the Android composition root for that environment.

The journey is: V1 address screen → CEP action → Continue → V2 checkout screen → coupon action → Back.

## API examples

```bash
curl http://localhost:8080/api/v1/screens/start
curl -X POST http://localhost:8080/api/v1/screens/address/actions/lookupAddress \
  -H 'Content-Type: application/json' \
  -d '{"screenId":"address","actionId":"lookupAddress","payload":{"cep":"30140071"}}'
curl -X POST http://localhost:8080/api/v1/screens/checkout/actions/validateCoupon \
  -H 'Content-Type: application/json' \
  -d '{"screenId":"checkout","actionId":"validateCoupon","payload":{"coupon":"POC20"}}'
```

For deterministic race tests, pass `X-Debug-Delay-Ms` (maximum 5000 ms) to an action request.

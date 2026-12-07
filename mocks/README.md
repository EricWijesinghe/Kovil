# mocks

WireMock fixtures for Toss Payments (confirm, cancel, webhook sample), SOLAPI (send), and juso.go.kr (address search).
Response bodies follow the public API docs' shapes with fake IDs and no keys. Served by the `wiremock` service in `compose/compose.yaml` on port 8089.

Layout: `wiremock/mappings/*.json` (request matchers) and `wiremock/__files/**` (bodies).

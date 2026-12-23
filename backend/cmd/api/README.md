# API server

- `main.go`: reads the environment, refuses an unsafe configuration, opens
  PostgreSQL and object storage, applies migrations and wires the routes.
- `server.go`: connection limits, serving and graceful shutdown; covered by
  `server_test.go`.
- `account.go`: optional account services; covered by
  `account_integration_test.go`.

## Connection limits

| Phase | Limit |
|---|---|
| Request headers | 10 s, 64 KiB |
| Whole request | 30 s |
| Response, counted from the end of the headers | 60 s |
| Idle keep-alive connection | 2 min |
| Requests in progress after SIGTERM/SIGINT | 10 s |

Uploads and downloads of whole files extend their own request to 15 minutes
after authorization; see
[`httpapi/transfer`](../../internal/httpapi/transfer/README.md). A reverse
proxy in front of the API needs limits at least as long for those routes.

## Startup refusals outside local development

These rules apply with `APP_ENV=production` and also whenever
`VERIFY_BASE_URL` or `PANEL_ORIGIN` is HTTPS or not a loopback address, so a
forgotten or misspelled `APP_ENV` does not switch them off. `config.Validate`
stops the process before it connects or listens when:

- `HMAC_KEY` is empty, shorter than 32 bytes or the development key;
- `DATABASE_URL` is invalid or uses the development password;
- `S3_ACCESS_KEY` or `S3_SECRET_KEY` has the development value, unless
  `STORAGE_BACKEND=local`.

An unset variable falls back to the development value, so forgetting one is
refused as well. Messages name the variable, never its value.
`cmd/panel-owner` runs the same validation. The rules are in
`internal/config/validate.go` and `internal/config/credentials.go`.
`infra/docker-compose.yml` is a development stack: with its default passwords
the API does not start under these rules.

# File transfer deadlines

The API server closes ordinary requests after short limits (see
[`cmd/api`](../../../cmd/api/README.md)). Three handlers carry whole files and
need longer: the Evidence upload, the Report PDF upload and the panel PDF view.

- `deadline.go`: `Allow` extends the read and write deadline of one request.
- `deadline_test.go`: both directions, wrapped writers and unsupported writers.
- `connection_test.go`: a slow upload and a slow download on a real connection
  with short server limits.

Call `Allow` inside the handler, after the route guard. Without it a slow
upload stops at the server limits; before the guard, anyone could hold a
connection open for the long period.

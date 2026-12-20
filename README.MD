# Telugu filmography API

Use a local PostgreSQL database. The default URL is `jdbc:postgresql://localhost:5432/telugumovies`. Set `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` and optionally `SPRING_DATASOURCE_URL`. For an empty database, apply [schema.sql](schema.sql) once with a database owner. The application does not change the schema.

Run `./mvnw spring-boot:run` or `.\mvnw.cmd spring-boot:run`. Tests use H2 and temporary files.

- `POST /save` accepts `{"filePath":"AlluArjun.txt","hero":"alluarjun"}`. The other hero values are `jrntr` and `mahesh`. Put UTF-8 text files directly in `FILMOGRAPHY_IMPORT_DIR` (default current directory). Each row contains tab-separated year, title and optional role. Further columns are ignored.
- Each import appends database rows and replaces the matching `*Object.txt` JSON Lines file. Re-importing creates duplicates. The database transaction and file replacement are separate operations. Check both if a commit fails.
- `POST /aaupdate` accepts `{"id":1,"critic":"good"}`. `GET /health` returns `OK`.
- The three DELETE routes `/aadelete`, `/ntrdelete` and `/maheshdelete` erase the corresponding table. The API binds to loopback by default. Keep this demo isolated because these routes have no authentication.

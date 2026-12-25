\getenv app_password APP_DB_PASSWORD
CREATE ROLE guvenli_ileti LOGIN PASSWORD :'app_password';
GRANT CONNECT ON DATABASE guvenli_ileti TO guvenli_ileti;
GRANT USAGE ON SCHEMA guvenli_ileti TO guvenli_ileti;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA guvenli_ileti TO guvenli_ileti;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA guvenli_ileti TO guvenli_ileti;

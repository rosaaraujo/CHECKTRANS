#!/bin/bash
set -euo pipefail
export PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin

destino=/etc/easypanel/backups/checktrans/db
conservar=14
lector=ubuntu
temporal="$destino/.nueva.tmp"
trap 'rm -f "$temporal"' EXIT
trap 'echo "$(date -u "+%F %T") UTC  ERROR: la copia no se ha hecho"' ERR

contenedor=$(docker ps --format '{{.Names}}' | grep '^checktrans_db\.')
docker exec "$contenedor" pg_dump -U postgres -Fc checktrans | gzip > "$temporal"
[ "$(zcat "$temporal" | head -c 5)" = PGDMP ]
chown "root:$lector" "$temporal"
chmod 640 "$temporal"

archivo="$destino/$(date -u +%Y-%m-%dT%H:%M:%S.000Z).sql.gz"
mv "$temporal" "$archivo"
ls -1 "$destino"/*.sql.gz | head -n "-$conservar" | xargs -r rm -f --
echo "$(date -u "+%F %T") UTC  OK: $(basename "$archivo") ($(stat -c %s "$archivo") bytes)"

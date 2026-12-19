#!/bin/bash
set -uo pipefail
export PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin

configuracion=/etc/checktrans/despliegue.conf
estado=/var/lib/checktrans/desplegado
cerrojo=/run/lock/checktrans-despliegue.lock

anotar() {
  echo "$(date -u "+%F %T") UTC  $*"
}

fallar() {
  anotar "ERROR: $*"
  exit 1
}

exec 9>"$cerrojo"
flock -n 9 || exit 0

[ -f "$configuracion" ] || fallar "no existe $configuracion"
[ "$(stat -c '%U %a' "$configuracion")" = "root 600" ] || fallar "$configuracion debe ser de root y con permisos 600"

REPOSITORIO=https://github.com/rosaaraujo/CHECKTRANS.git
RAMA=produccion
ESPERA_MAXIMA=1200
INTERVALO=15
URL_DESPLIEGUE=
URL_SALUD=
SERVICIO_APP=checktrans_app
. "$configuracion"

[ -n "$URL_DESPLIEGUE" ] || fallar "falta URL_DESPLIEGUE en $configuracion"
[ -n "$URL_SALUD" ] || fallar "falta URL_SALUD en $configuracion"
[ -n "$SERVICIO_APP" ] || fallar "falta SERVICIO_APP en $configuracion"

forzar=no
[ "${1:-}" = "--forzar" ] && forzar=si

remota=$(timeout 60 git ls-remote "$REPOSITORIO" "refs/heads/$RAMA" | cut -f1)
[ -n "$remota" ] || fallar "no se ha podido consultar la rama $RAMA en GitHub"

mkdir -p "$(dirname "$estado")"
anterior=$(cat "$estado" 2>/dev/null || true)

if [ -z "$anterior" ] && [ "$forzar" = no ]; then
  echo "$remota" > "$estado"
  anotar "INICIO: se toma ${remota:0:7} como versión desplegada"
  exit 0
fi

[ "$remota" = "$anterior" ] && [ "$forzar" = no ] && exit 0

echo "$remota" > "$estado"
anotar "NUEVA: ${remota:0:7} (antes ${anterior:0:7})"

contenedores() {
  docker ps --filter "status=running" --format '{{.ID}} {{.Names}}' | awk -v s="$SERVICIO_APP." 'index($2, s) == 1 {print $1}' | sort
}

previos=$(contenedores)
[ -n "$previos" ] || anotar "AVISO: no hay ningún contenedor de $SERVICIO_APP en marcha"

checktrans-copia || fallar "la copia ha fallado; no se despliega ${remota:0:7}"

curl -fsS -o /dev/null --max-time 60 -X POST "$URL_DESPLIEGUE" \
  || curl -fsS -o /dev/null --max-time 60 "$URL_DESPLIEGUE" \
  || fallar "Easypanel no ha aceptado la petición de despliegue de ${remota:0:7}"
anotar "DESPLIEGUE pedido a Easypanel"

inicio=$SECONDS
while [ $((SECONDS - inicio)) -lt "$ESPERA_MAXIMA" ]; do
  sleep "$INTERVALO"
  nuevos=$(comm -13 <(echo "$previos") <(contenedores))
  if [ -n "$nuevos" ] && curl -fsS --max-time 10 "$URL_SALUD" 2>/dev/null | grep -q '"status":"UP"'; then
    anotar "OK: ${remota:0:7} en marcha en $((SECONDS - inicio)) s"
    exit 0
  fi
done

fallar "${remota:0:7} no está en marcha tras $ESPERA_MAXIMA s; sigue la versión anterior o el servicio está parado"

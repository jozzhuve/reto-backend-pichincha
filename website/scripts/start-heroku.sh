#!/bin/sh
set -u

# Usa el puerto asignado por Heroku sin escribir en el directorio de configuración de la imagen.
port="${PORT:-8080}"
case "$port" in
    ''|*[!0-9]*) printf '%s\n' "Puerto HTTP no válido." >&2; exit 1 ;;
esac
if [ "${#port}" -gt 5 ] || [ "$port" -lt 1024 ] || [ "$port" -gt 65535 ]; then
    printf '%s\n' "El puerto HTTP debe estar entre 1024 y 65535." >&2
    exit 1
fi

sed "s/listen 8080;/listen $port;/" /etc/nginx/conf.d/default.conf > /tmp/pichincha-server.conf || exit 1
exec nginx -c /etc/nginx/heroku.conf -g 'daemon off;'

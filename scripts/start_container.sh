#!/bin/sh
set -u

# Genera las claves JWT locales sin almacenarlas en el repositorio ni en la imagen.
key_file=/app/keys/support.jwt

fail() {
    printf '%s\n' "$1" >&2
    exit 1
}

generate_key() {
    value=$(head -c 32 /dev/urandom | base64) || return 1
    [ "${#value}" -eq 44 ] || return 1
    printf '%s' "$value"
}

case "${1:-}" in
    support)
        # Soporte crea una clave interna compartida solo cuando no se configura externamente.
        if [ -z "${APP_SUPPORT_JWT_SECRET:-}" ]; then
            if [ ! -s "$key_file" ]; then
                APP_SUPPORT_JWT_SECRET=$(generate_key) || fail "No se pudo generar la clave interna."
                (umask 077; printf '%s\n' "$APP_SUPPORT_JWT_SECRET" > "$key_file") \
                    || fail "No se pudo guardar la clave interna."
            else
                APP_SUPPORT_JWT_SECRET=$(cat "$key_file") || fail "No se pudo leer la clave interna."
            fi
        fi
        export APP_SUPPORT_JWT_SECRET
        ;;
    experience)
        # Experiencia lee la clave interna y genera la clave de la API pública en cada arranque.
        if [ -z "${APP_SUPPORT_JWT_SECRET:-}" ]; then
            APP_SUPPORT_JWT_SECRET=$(cat "$key_file") || fail "No se pudo leer la clave interna de Soporte."
        fi
        if [ -z "${APP_JWT_SECRET:-}" ]; then
            APP_JWT_SECRET=$(generate_key) || fail "No se pudo generar la clave de Experiencia."
        fi
        [ "$APP_JWT_SECRET" != "$APP_SUPPORT_JWT_SECRET" ] || fail "Las claves JWT deben ser distintas."
        export APP_JWT_SECRET APP_SUPPORT_JWT_SECRET
        ;;
    *)
        fail "Servicio desconocido."
        ;;
esac

exec java -jar /app/application.jar

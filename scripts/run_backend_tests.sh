#!/usr/bin/env bash
set -uo pipefail

# Controles heredados de PUKLLAY Core; las pruebas de carga se aíslan del classpath de Karate.
usage() {
  printf 'Uso: %s {quality|karate|security|load|release}\n' "$0" >&2
}

if [[ "$#" -ne 1 ]]; then
  usage
  exit 2
fi

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)" || exit $?
cd "${ROOT_DIR}" || exit $?

if [[ -x "./mvnw" ]]; then
  MVN=(./mvnw)
elif command -v mvn >/dev/null 2>&1; then
  MVN=(mvn)
else
  echo "No se encontró Maven ni Maven Wrapper." >&2
  exit 1
fi

require_nvd_api_key() {
  if [[ -z "${NVD_API_KEY:-}" ]]; then
    echo "Falta NVD_API_KEY; configúrala en el entorno antes de security o release." >&2
    return 2
  fi
}

case "$1" in
  quality)
    "${MVN[@]}" -B verify -Pquality-code,coverage || exit $?
    ;;
  karate)
    "${MVN[@]}" -B -pl acceptance-tests -am test -Pkarate -Dtest=KarateApiTest -Dsurefire.failIfNoSpecifiedTests=false || exit $?
    ;;
  security)
    require_nvd_api_key || exit $?
    "${MVN[@]}" -B verify -Psecurity-sca -DnvdApiKeyEnvironmentVariable=NVD_API_KEY || exit $?
    ;;
  load)
    "${MVN[@]}" -B -pl acceptance-tests -am verify -Pload || exit $?
    ;;
  release)
    require_nvd_api_key || exit $?
    "${MVN[@]}" -B verify -Pquality-code,coverage,security-sca,karate -DnvdApiKeyEnvironmentVariable=NVD_API_KEY || exit $?
    ;;
  *)
    usage
    exit 2
    ;;
esac

printf 'PICHINCHA gate %s: PASS\n' "$1"

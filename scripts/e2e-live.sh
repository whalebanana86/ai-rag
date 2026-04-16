#!/usr/bin/env bash

set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8081}"
TIMEOUT_SECONDS="${TIMEOUT_SECONDS:-120}"
SLEEP_SECONDS="${SLEEP_SECONDS:-2}"
DOCKER_BIN="${DOCKER_BIN:-docker}"
APP_SERVICE_NAME="${APP_SERVICE_NAME:-app}"
USE_DOCKER_EXEC="${USE_DOCKER_EXEC:-auto}"
current_step="initializing"

timestamp="$(date +%s)"
title="E2E Live Document ${timestamp}"
source_name="scripts/e2e-live.sh"
content="AIRAG live mode verification document ${timestamp}. This document proves that PostgreSQL pgvector retrieval and the configured AI provider are wired end-to-end."
question="What proves that the live verification document was registered?"

log() {
  printf '[e2e-live] %s\n' "$1"
}

fail() {
  printf '[e2e-live] ERROR: %s\n' "$1" >&2
  exit 1
}

dump_app_logs() {
  if docker_exec_available; then
    local logs
    logs="$("${DOCKER_BIN}" compose logs --no-color --tail=120 "${APP_SERVICE_NAME}" 2>&1 || true)"
    if [ -n "${logs}" ]; then
      printf '[e2e-live] app error summary:\n' >&2
      printf '%s\n' "${logs}" | grep -E 'ERROR|Exception|Bad Request|Incorrect API key|failed' >&2 || true
      printf '[e2e-live] recent app logs:\n' >&2
      printf '%s\n' "${logs}" >&2
    fi
  fi
}

on_error() {
  local exit_code="$?"
  printf '[e2e-live] ERROR: step failed: %s\n' "${current_step}" >&2
  dump_app_logs
  exit "${exit_code}"
}

require_command() {
  if ! command -v "$1" >/dev/null 2>&1; then
    fail "required command not found: $1"
  fi
}

docker_exec_available() {
  command -v "${DOCKER_BIN}" >/dev/null 2>&1 && \
    "${DOCKER_BIN}" compose ps "${APP_SERVICE_NAME}" >/dev/null 2>&1
}

should_use_docker_exec() {
  case "${USE_DOCKER_EXEC}" in
    1|true|yes)
      return 0
      ;;
    0|false|no)
      return 1
      ;;
    auto)
      ! curl -fsS "${BASE_URL}/api/v1/system/overview" >/dev/null 2>&1 && docker_exec_available
      ;;
    *)
      fail "USE_DOCKER_EXEC must be one of: auto, true, false"
      ;;
  esac
}

api_get() {
  local path="$1"

  if should_use_docker_exec; then
    "${DOCKER_BIN}" compose exec -T "${APP_SERVICE_NAME}" \
      wget -qO- "http://localhost:8081${path}"
  else
    curl -fsS "${BASE_URL}${path}"
  fi
}

api_post() {
  local path="$1"
  local payload="$2"

  if should_use_docker_exec; then
    "${DOCKER_BIN}" compose exec -T "${APP_SERVICE_NAME}" \
      wget -qO- \
      --header='Content-Type: application/json' \
      --post-data="${payload}" \
      "http://localhost:8081${path}"
  else
    curl -fsS \
      -X POST \
      -H 'Content-Type: application/json' \
      -d "${payload}" \
      "${BASE_URL}${path}"
  fi
}

wait_for_app() {
  local deadline
  deadline=$(( $(date +%s) + TIMEOUT_SECONDS ))

  until api_get "/api/v1/system/overview" >/dev/null 2>&1; do
    if [ "$(date +%s)" -ge "$deadline" ]; then
      fail "application did not become ready within ${TIMEOUT_SECONDS}s"
    fi
    sleep "${SLEEP_SECONDS}"
  done
}

register_document() {
  local payload
  payload=$(cat <<EOF
{"title":"${title}","source":"${source_name}","content":"${content}"}
EOF
)

  api_post "/api/v1/documents" "${payload}"
}

query_rag() {
  local payload
  payload=$(cat <<EOF
{"question":"${question}","topK":3}
EOF
)

  api_post "/api/v1/rag/query" "${payload}"
}

assert_contains() {
  local haystack="$1"
  local needle="$2"
  local message="$3"

  if [[ "${haystack}" != *"${needle}"* ]]; then
    fail "${message}"
  fi
}

main() {
  trap on_error ERR

  require_command curl

  if [ "${USE_DOCKER_EXEC}" != "false" ] && docker_exec_available; then
    log "docker compose app service detected"
  fi

  current_step="wait-for-app"
  log "waiting for app at ${BASE_URL}"
  wait_for_app

  current_step="register-document"
  log "registering verification document"
  register_response="$(register_document)"
  assert_contains "${register_response}" "\"title\":\"${title}\"" "document registration response did not contain the expected title"

  current_step="query-rag"
  log "querying RAG endpoint"
  query_response="$(query_rag)"
  assert_contains "${query_response}" "\"contexts\"" "RAG query response did not include contexts"
  assert_contains "${query_response}" "${title}" "RAG query response did not reference the registered document title"

  current_step="completed"
  log "live E2E verification passed"
  printf '%s\n' "${query_response}"
}

main "$@"

#!/bin/sh
set -e
ip="${1:?Uso: sh scripts/certificado-local.sh IP_DE_ESTE_ORDENADOR}"
mkdir -p certs
MSYS_NO_PATHCONV=1 openssl req -x509 -newkey rsa:2048 -nodes -days 365 \
    -keyout certs/local.key -out certs/local.crt \
    -subj "/CN=$ip" \
    -addext "subjectAltName=IP:$ip,DNS:localhost,IP:127.0.0.1"
echo "Certificado creado en certs/ para https://$ip:8443"

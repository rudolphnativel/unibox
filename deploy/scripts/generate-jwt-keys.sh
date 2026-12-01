#!/bin/sh
# Generates the RSA key pair used to sign access tokens. Never commit the output.
set -eu

out="${1:-$(dirname "$0")/../keys}"
mkdir -p "$out"
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out "$out/jwt-private.pem"
openssl pkey -in "$out/jwt-private.pem" -pubout -out "$out/jwt-public.pem"
chmod 600 "$out/jwt-private.pem"
echo "Keys written to $out"

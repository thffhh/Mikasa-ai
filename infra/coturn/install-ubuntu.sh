#!/usr/bin/env bash
set -Eeuo pipefail

if [[ "${EUID}" -ne 0 ]]; then
  echo "Run as root: sudo bash infra/coturn/install-ubuntu.sh" >&2
  exit 1
fi

command -v apt-get >/dev/null || { echo "This installer supports Ubuntu/Debian with apt." >&2; exit 1; }
export DEBIAN_FRONTEND=noninteractive

echo "Mikasa Coturn installer — Ubuntu 22.04/24.04"
read -r -p "TURN DNS name (or public IPv4 for initial testing): " TURN_REALM
read -r -p "Public IPv4 or PUBLIC_IPV4/PRIVATE_IPV4 mapping: " TURN_EXTERNAL_IP
[[ -n "$TURN_REALM" && -n "$TURN_EXTERNAL_IP" ]] || { echo "Realm and external IP are required." >&2; exit 1; }

apt-get update
apt-get install -y ca-certificates curl openssl ufw
if ! command -v docker >/dev/null 2>&1; then
  apt-get install -y docker.io
fi
if ! docker compose version >/dev/null 2>&1; then
  apt-get install -y docker-compose-v2
fi
systemctl enable --now docker

INSTALL_DIR=/opt/mikasa-coturn
install -d -m 700 "$INSTALL_DIR"
TURN_SHARED_SECRET="$(openssl rand -hex 32)"
umask 077
cat > "$INSTALL_DIR/.env" <<EOF
TURN_REALM=$TURN_REALM
TURN_EXTERNAL_IP=$TURN_EXTERNAL_IP
TURN_SHARED_SECRET=$TURN_SHARED_SECRET
EOF

cat > "$INSTALL_DIR/compose.yaml" <<'EOF'
services:
  coturn:
    image: coturn/coturn:4.19.2
    container_name: mikasa-coturn
    restart: unless-stopped
    network_mode: host
    command:
      - --no-cli
      - --log-file=stdout
      - --realm=${TURN_REALM}
      - --server-name=${TURN_REALM}
      - --external-ip=${TURN_EXTERNAL_IP}
      - --use-auth-secret
      - --static-auth-secret=${TURN_SHARED_SECRET}
      - --fingerprint
      - --no-multicast-peers
      - --no-loopback-peers
      - --listening-port=3478
      - --min-port=49160
      - --max-port=49200
      - --no-tls
      - --no-dtls
EOF

chmod 600 "$INSTALL_DIR/.env"
cd "$INSTALL_DIR"
docker compose up -d
docker compose ps

# Add host firewall rules without enabling UFW or changing SSH policy.
if command -v ufw >/dev/null 2>&1 && ufw status | grep -q "Status: active"; then
  ufw allow 3478/udp
  ufw allow 3478/tcp
  ufw allow 49160:49200/udp
fi

PUBLIC_HOST="${TURN_REALM}"
cat <<EOF

Coturn container started.
TURN host: $PUBLIC_HOST
Client URLs:
  turn:$PUBLIC_HOST:3478?transport=udp
  turn:$PUBLIC_HOST:3478?transport=tcp

IMPORTANT:
- Open inbound UDP/TCP 3478 and UDP 49160-49200 in your CLOUD firewall/security group.
- The TURN_SHARED_SECRET is stored only in $INSTALL_DIR/.env. Do not commit or share it.
- Configure your trusted backend to mint short-lived TURN REST credentials using this secret.
- This setup disables TURN-over-TLS; add a DNS name and TLS certificate before requiring turns: on TCP 5349.
- GitHub Actions can validate/deploy this configuration but cannot host the relay 24/7.
- Check logs: cd $INSTALL_DIR && docker compose logs -f
EOF

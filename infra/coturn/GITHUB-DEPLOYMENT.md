# Deploy Mikasa Coturn from GitHub

GitHub stores and validates the deployment files. It does **not** provide a permanent public UDP server. GitHub-hosted Actions jobs are temporary (maximum six hours), and Actions runners are not a supported always-on TURN host.

## What you need once

A Linux VM/VPS with:
- Ubuntu 22.04 or 24.04 (x86_64 or ARM64)
- A public IPv4 address and inbound UDP/TCP support
- Root/sudo access
- A provider firewall/security group that can open UDP 3478, TCP 3478, and UDP 49160-49200

The VM is the only paid/hosted dependency. Coturn itself is open-source and has no per-minute vendor quota. VM compute, public IP, bandwidth/egress, and snapshots may still cost money. A free VM is provider-dependent and not guaranteed.

## Install

On the VM, clone the repository and run:

```bash
git clone https://github.com/thffhh/Mikasa-ai.git
cd Mikasa-ai
sudo bash infra/coturn/install-ubuntu.sh
```

The installer asks for:
- TURN realm: preferably a DNS hostname; public IP is acceptable for initial testing.
- External IP: public IPv4, or PUBLIC_IPV4/PRIVATE_IPV4 when the VM is behind 1:1 NAT.

It installs Docker, generates a random 256-bit shared secret, writes a private `/opt/mikasa-coturn/.env`, starts Coturn, and adds UFW rules only if UFW is already active. It does not enable UFW or alter SSH access.

## Cloud firewall

Separately open these inbound rules at the cloud provider:
- UDP 3478
- TCP 3478
- UDP 49160-49200

Keep SSH (TCP 22) restricted to your own IP. Do not expose Docker's remote API.

## Connect Mikasa

ICE URLs:
- `turn:YOUR_HOST:3478?transport=udp`
- `turn:YOUR_HOST:3478?transport=tcp`

The app must obtain temporary credentials from an authenticated trusted backend. Coturn REST credentials are:
- username: `<expiry-unix-seconds>:<user-id>`
- password: Base64(HMAC-SHA1(TURN_SHARED_SECRET, username))

Never put the shared secret in Android, Firestore-readable documents, GitHub commits, Actions logs, or chat. Use a backend secret store and short credential expiry (for example, one hour). The current app's Firebase Function must be updated to mint credentials from this Coturn secret before switching away from Cloudflare TURN.

## Verify

1. On the VM: `cd /opt/mikasa-coturn && docker compose ps`
2. Logs: `docker compose logs --tail=100 coturn`
3. Test from two devices on different networks using WebRTC Trickle ICE or the app.
4. Confirm the selected ICE candidate is `relay` during a forced TURN test.

## Cost and limitations

- Coturn software and this repository setup: free/open-source.
- VM: free only if a cloud provider grants an eligible always-on VM; otherwise compute charges apply.
- Network: TURN relays media, so bandwidth/egress can be the main cost. Two-way relayed audio consumes substantially more server traffic than direct P2P.
- Capacity depends on VM CPU, NIC throughput, provider bandwidth caps, and concurrent calls; no unlimited capacity is implied.
- This starter config supports UDP/TCP TURN on port 3478 and UDP relay ports. It disables TLS/DTLS; production `turns:` on 5349 needs a DNS name, certificate and additional firewall/configuration.
- Do not run an unauthenticated/open relay. Monitor traffic, restrict credential issuance and rotate the secret if exposed.

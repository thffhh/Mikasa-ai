# Mikasa self-hosted TURN (Coturn)

This runs Coturn on an Ubuntu VM. Coturn is free/open-source; the VM and its network availability are the hosting dependency. Oracle Cloud Always Free compute may be suitable when capacity is available, but it is not guaranteed.

## 1. Create a free VM

In Oracle Cloud, create an **Always Free Eligible** Ubuntu ARM VM in your home region. Keep the instance within the Always Free limits shown in the console. Assign a public IPv4 address. Do not add paid resources or upgrade the account just to follow this guide.

## 2. Open network ports

In the VM's cloud network security list / network security group, allow inbound:
- UDP 3478 (TURN)
- TCP 3478 (TURN over TCP fallback)
- UDP 49160-49200 (relayed media)

Also allow the same ports in the Ubuntu firewall. Restrict SSH (TCP 22) to your own IP where possible. Never expose Docker's remote API.

## 3. Install Docker and start Coturn

Install Docker Engine and the Docker Compose plugin using Docker's official Ubuntu instructions. Then:

```bash
cd infra/coturn
cp .env.example .env
nano .env
```

Set TURN_REALM to the VM's public DNS name (or public IP for initial testing). Set TURN_EXTERNAL_IP to `PUBLIC_IPV4/PRIVATE_VNIC_IPV4`; find the private VNIC IPv4 in the Oracle instance details and the public IPv4 in its public IP details. Coturn needs this mapping because the public address is NAT-mapped to the VM's private interface.

Generate a strong secret:

```bash
openssl rand -hex 32
```

Put that output in TURN_SHARED_SECRET in the server's .env file. Do not put it in GitHub, the APK, Firebase client config, or chat.

Start the service:

```bash
docker compose up -d
docker compose logs -f coturn
```

The Compose service uses host networking and the public/private IP mapping so Coturn can advertise the correct relay address. Ensure the VM firewall allows the ports above.

## 4. Generate short-lived TURN credentials

The backend must generate TURN REST credentials, never the Android app. For a username expiry timestamp:

```text
username = "<expiry-unix-seconds>:<user-id>"
password = Base64(HMAC-SHA1(TURN_SHARED_SECRET, username))
```

Use a short expiry (for example, one hour), authenticate the caller, and return only the short-lived username/password and ICE server URLs. Store TURN_SHARED_SECRET only in the backend's secret manager/environment.

ICE URLs:
- turn:<VM_PUBLIC_IP_OR_HOST>:3478?transport=udp
- turn:<VM_PUBLIC_IP_OR_HOST>:3478?transport=tcp

Do not advertise this server publicly until a real two-network WebRTC test succeeds.

## 5. Important limitations

- This is a self-hosted relay, not a free hosted service. Oracle Always Free resources are subject to eligibility, region capacity, account rules, and idle-instance reclamation.
- UDP 3478 and relay UDP ports must be reachable from the public internet. Some networks block UDP; TCP fallback is included, but this configuration does not provide TURN-over-TLS on 5349.
- Add TLS certificates and enable TLS/DTLS before production if TURN-over-TLS is required.
- Monitor bandwidth and abuse. Rate-limit credential issuance and keep credentials short-lived.
- Never run an unauthenticated/open TURN relay.

# Mikasa infrastructure

- `coturn/`: self-hosted WebRTC TURN relay deployment template.
- Firebase remains the app's identity, Firestore signaling and push-notification layer.
- GitHub Actions builds/tests source; it is not a 24/7 server.

See [Coturn deployment guide](coturn/README.md). Cloud account creation, VM provisioning, public IP assignment, cloud firewall changes, and Firebase secret configuration require the project owner's account and must be completed/approved by the owner.

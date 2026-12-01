# Kubernetes deployment

Kustomize manifests:

| Path | Content |
| --- | --- |
| `base/` | Namespace, the four applications, autoscaling, disruption budgets, ingress and network policies |
| `overlays/local/` | Local cluster (kind, minikube): in-cluster PostgreSQL, Redis and Mailpit, secrets generated from local files |

## What the base provides

- Two replicas per application at least, spread over nodes, scaled on CPU by a HorizontalPodAutoscaler (2 to 6) and protected by a PodDisruptionBudget. Rolling updates never remove a ready pod before its replacement is ready.
- Load balancing: the Ingress sends `/api` to the gateway `Service` and everything else to the frontend; each `Service` spreads requests over the ready pods. The gateway reaches the other services through their `Service` DNS names.
- Startup, liveness and readiness probes on the Spring Boot management port.
- Restricted Pod Security: non-root users, read-only root file systems, no Linux capabilities, `RuntimeDefault` seccomp, no service account token.
- Network policies deny all incoming traffic except: ingress controller to frontend and gateway, gateway to auth-service and mail-service, mail-service to auth-service (JWKS).

## Secrets expected by the base

Create them with your secret manager (External Secrets, Sealed Secrets, Vault…). They are never stored in Git.

| Secret | Keys | Used by |
| --- | --- | --- |
| `unibox-auth-db` | `username`, `password` | auth-service |
| `unibox-mail-db` | `username`, `password` | mail-service |
| `unibox-redis` | `password` | gateway |
| `unibox-smtp` | `username`, `password` | auth-service (account emails) |
| `unibox-mail-credentials` | `key` (32 bytes, base64) | mail-service (encryption of mailbox passwords) |
| `unibox-jwt` | `private.pem`, `public.pem` | auth-service (token signing) |
| `unibox-tls` | TLS certificate | Ingress |

Non-secret settings (public URL, database URLs, SMTP host…) are in the `unibox-config` ConfigMap.

## Local cluster with kind

```bash
kind create cluster --name unibox
kubectl apply -f https://kind.sigs.k8s.io/examples/ingress/deploy-ingress-nginx.yaml

# Images
for service in gateway auth-service mail-service; do
  docker build --build-arg SERVICE=$service -t unibox/$service:local backend
done
docker build -t unibox/frontend:local frontend
for image in gateway auth-service mail-service frontend; do
  kind load docker-image unibox/$image:local --name unibox
done

# Secrets: copy each example and replace every change-me value
cd deploy/k8s/overlays/local/secrets
for file in *.env.example; do cp "$file" "${file%.example}"; done
../../../../scripts/generate-jwt-keys.sh .
cd -

kubectl apply -k deploy/k8s/overlays/local
kubectl -n unibox get pods -w
```

Open http://unibox.localhost. Read the emails sent by Unibox with
`kubectl -n unibox port-forward svc/mailpit 8025` and http://localhost:8025.

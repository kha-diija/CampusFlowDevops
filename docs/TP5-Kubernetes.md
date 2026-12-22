# TP5 — Déploiement CampusFlow sur Kubernetes

## A. Présentation

CampusFlow est composé d'un frontend React servi par Nginx, d'un backend Spring Boot et de PostgreSQL. Kubernetes sera utilisé dans le namespace `campusflow`.

Docker Compose reste réservé au développement local avec trois services : `db`, `api` et `frontend`. Kubernetes utilise une base indépendante, avec un PostgreSQL déployé dans le cluster et son propre PVC. Les données Compose ne sont donc pas automatiquement migrées vers Kubernetes.

## B. Architecture réelle constatée

- Backend : Spring Boot Java 21, port conteneur `8080`, contexte `/api`.
- Frontend : build React/Vite servi par Nginx, port conteneur `80`.
- Accès navigateur Compose : frontend sur `localhost:3000`, API derrière nginx sur `/api`; accès direct API sur `localhost:8081`.
- PostgreSQL Compose : `postgres:16-alpine`, base `campusflow`, utilisateur `campus`, port interne `5432`.
- API React : `/api` par défaut grâce à `VITE_API_URL || '/api'`.
- Actuator a été ajouté minimalement au backend; l'URL est `/api/actuator/health`.
- Le frontend communique avec le backend grâce au proxy Nginx `/api/` vers le Service Kubernetes `api:8080`.

## C. Préparation Minikube

Docker Desktop doit être démarré avant ces commandes.

```powershell
minikube status
kubectl get nodes
kubectl get nodes -o wide
```

Si Minikube est arrêté ou Docker Desktop indisponible : démarrer Docker Desktop, puis exécuter uniquement selon les besoins :

```powershell
minikube start
minikube status
```

Ne pas exécuter de commande supprimant Minikube ou ses volumes.

## D. Structure Kubernetes

- `namespace.yaml` : namespace dédié.
- `configmap.yaml` : paramètres non sensibles.
- `secret.example.yaml` : modèle à valeurs factices.
- `postgres.yaml` : PVC, Deployment, probes et Service PostgreSQL.
- `backend.yaml` : 3 répliques, Service interne `campusflow-backend` et alias `api`.
- `frontend.yaml` : 2 répliques, Service NodePort `30080`.
- `kustomization.yaml` : application groupée des ressources.

## E. Secrets

Ne versionner aucun secret réel. Créer localement le Secret depuis PowerShell :

```powershell
kubectl -n campusflow create secret generic campusflow-secret `
  --from-literal=POSTGRES_PASSWORD='VOTRE_MOT_DE_PASSE' `
  --from-literal=DB_PASSWORD='VOTRE_MOT_DE_PASSE' `
  --from-literal=JWT_SECRET='VOTRE_CLE_JWT_LONGUE_ET_SECRETE'
```

Une version réelle locale, par exemple `k8s/secret.yaml`, doit être ignorée par Git. `secret.example.yaml` ne contient que des valeurs factices.

## F. Images locales avec Minikube

Les manifestes utilisent des tags fixes `1.0` afin que le déploiement soit reproductible. Pour l'usage local sans Docker Hub :

```powershell
docker build -t campusflowdeops:1.0 backend
docker build -t campusflowdeops-frontend:1.0 frontend
minikube image load campusflowdeops:1.0
minikube image load campusflowdeops-frontend:1.0
```

Les images locales existent seulement dans Docker Desktop. `minikube image load` copie l'image dans le cache du nœud. Les images Docker Hub sont accessibles par tout nœud disposant d'une connexion réseau et sont préférables pour Jenkins. Ne copier jamais le kubeconfig ni ouvrir une connexion dangereuse.

## G. Déploiement

Créer le Secret réel avant l'application. Puis :

```powershell
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/configmap.yaml
kubectl apply -f k8s/postgres.yaml
kubectl wait --namespace campusflow --for=condition=ready pod -l app.kubernetes.io/name=postgres --timeout=180s
kubectl apply -f k8s/backend.yaml
kubectl apply -f k8s/frontend.yaml
```

Alternative groupée après création du Secret :

```powershell
kubectl apply -k k8s
```

Kustomize doit être utilisé avec un Secret réel déjà créé, car `kustomization.yaml` ne référence pas `secret.example.yaml`.

Vérifications :

```powershell
kubectl get all -n campusflow
kubectl get pods -n campusflow -o wide
kubectl get pvc -n campusflow
kubectl get endpoints -n campusflow
kubectl describe deployment campusflow-backend -n campusflow
```

Accès Windows :

```powershell
minikube service campusflow-frontend -n campusflow
```

Le frontend est NodePort `30080`. Alternative sans navigateur automatique :

```powershell
kubectl port-forward -n campusflow service/campusflow-frontend 3000:80
```

Ouvrir ensuite `http://localhost:3000`.

## H. Probes

- `readinessProbe` indique si un Pod peut recevoir du trafic. Kubernetes retire du Service un Pod non Ready.
- `livenessProbe` indique si le processus reste vivant. Un échec entraîne un redémarrage du conteneur.
- PostgreSQL utilise les probes `pg_isready`.
- Backend : `/api/actuator/health` sur le port HTTP `8080`.
- Frontend : `/` sur le port `80`.

Vérifier :

```powershell
kubectl get pods -n campusflow
kubectl describe pod -n campusflow -l app.kubernetes.io/name=backend
kubectl logs -n campusflow -l app.kubernetes.io/name=backend --tail=100
```

## I. Mise à l'échelle

Le backend est choisi pour trois répliques : il est sans état et Spring Security utilise des JWT, alors qu'une troisième instance PostgreSQL provoquerait des bases indépendantes. Frontend reste à 2 répliques.

```powershell
kubectl get deployment campusflow-backend -n campusflow
kubectl scale deployment campusflow-backend --replicas=5 -n campusflow
kubectl get pods -n campusflow -l app.kubernetes.io/name=backend -w
kubectl scale deployment campusflow-backend --replicas=3 -n campusflow
kubectl get pods -n campusflow -l app.kubernetes.io/name=backend
```

Pour une modification persistante, changer `replicas: 3` dans `k8s/backend.yaml`, puis `kubectl apply -f k8s/backend.yaml`. Une modification uniquement par `kubectl scale` est temporaire : le prochain apply du YAML peut rétablir 3.

## J. Mise à jour et rollback

Préparer une deuxième version locale :

```powershell
docker build -t campusflowdeops:1.1 backend
minikube image load campusflowdeops:1.1
kubectl set image deployment/campusflow-backend backend=campusflowdeops:1.1 -n campusflow
kubectl rollout status deployment/campusflow-backend -n campusflow
kubectl rollout history deployment/campusflow-backend -n campusflow
kubectl get deployment campusflow-backend -n campusflow -o jsonpath='{.spec.template.spec.containers[0].image}'
```

Rollback :

```powershell
kubectl rollout undo deployment/campusflow-backend -n campusflow
kubectl rollout status deployment/campusflow-backend -n campusflow
kubectl rollout history deployment/campusflow-backend -n campusflow
kubectl get deployment campusflow-backend -n campusflow -o jsonpath='{.spec.template.spec.containers[0].image}'
```

Même procédure pour le frontend avec `campusflowdeops-frontend:1.0` puis `1.1` et le conteneur `frontend`.

Avec Docker Hub, remplacer l'image par `UTILISATEUR/campusflowdeops:1.1`, en configurant `imagePullPolicy: IfNotPresent` pour une image déjà chargée ou `Always` pour forcer la vérification du registre.

## K. Diagnostic

- `Pending` : manque CPU/mémoire/PV ou scheduler bloqué.
- `ImagePullBackOff` / `ErrImagePull` : image absente, nom/tag incorrect ou droits Docker Hub.
- `CrashLoopBackOff` : conteneur démarre puis s'arrête.
- `FailedScheduling` : contraintes, capacité ou PVC incompatibles.
- Pod non Ready : readiness ou dépendance d'application non disponible.

Commandes :

```powershell
kubectl get pods -n campusflow
kubectl get pods -n campusflow -o wide
kubectl describe pod <pod> -n campusflow
kubectl logs <pod> -n campusflow --all-containers
kubectl logs <pod> -n campusflow --previous
kubectl get events -n campusflow --sort-by=.lastTimestamp
kubectl rollout status deployment/campusflow-backend -n campusflow
kubectl get endpoints -n campusflow
kubectl describe service campusflow-backend -n campusflow
kubectl get events --field-selector involvedObject.kind=Pod -n campusflow
```

Pour les probes, examiner la section Events du `kubectl describe pod`, vérifier le healthcheck avec un port-forward temporaire ou le log backend :

```powershell
kubectl port-forward -n campusflow deployment/campusflow-backend 8080:8080
```

Puis tester `http://localhost:8080/api/actuator/health` dans un autre terminal.

## L. Jenkins et séparation Jenkins/Windows

Le Jenkins existant reste adapté à son objectif Docker Compose. Jenkins peut construire et pousser les images sur Docker Hub depuis Ubuntu. Il ne doit pas recevoir automatiquement le kubeconfig Windows. La solution recommandée est un Agent Windows autorisé à appeler uniquement le cluster local, ou une méthode d'accès Kubernetes approuvée par l'administrateur. Tout déploiement automatique vers un kubeconfig partagé doit être limité au namespace `campusflow` et aux droits minimaux.

Un stage Kubernetes futur peut utiliser les tags Jenkins (`1.<BUILD_NUMBER>`), publier `REG_USER/campusflowdeops:TAG`, puis appeler `kubectl set image` depuis l'Agent Windows autorisé.

## M. Nettoyage contrôlé

Supprimer uniquement les ressources CampusFlow :

```powershell
kubectl delete -f k8s/frontend.yaml
kubectl delete -f k8s/backend.yaml
kubectl delete -f k8s/postgres.yaml
kubectl delete -f k8s/configmap.yaml
kubectl delete secret campusflow-secret -n campusflow
kubectl delete namespace campusflow
```

Attention : supprimer `postgres.yaml` seul supprime le Deployment mais pas nécessairement le PVC. Supprimer le namespace supprime également le PVC et les données PostgreSQL Kubernetes. Ne pas supprimer Docker Desktop, les images Docker, les volumes Compose ou Minikube.

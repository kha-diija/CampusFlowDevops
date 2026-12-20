# Guide d’exécution CampusFlow pour l’équipe

Ce guide permet à chaque membre de l’équipe de récupérer et exécuter CampusFlow avec Docker Compose ou Kubernetes.

## 1. Prérequis Windows

Installer :

- Git
- Docker Desktop
- Java 21
- Maven
- Node.js 20
- Minikube
- kubectl

Vérifier les outils :

```powershell
git --version
docker version
java -version
node --version
npm --version
kubectl version --client
minikube version
```

Docker Desktop doit être démarré avant toute commande Docker ou Minikube.

## 2. Cloner le dépôt

```powershell
git clone <URL_DU_DEPOT_GITHUB>
cd CampusFlowDeops
```

Les valeurs secrètes locales ne sont pas contenues dans le dépôt Git.

## 3. Configuration locale du frontend

Créer `frontend/.env` avec une URL relative :

```text
VITE_API_URL=/api
```

Ce fichier est ignoré par Git. Pour une exécution avec Docker Compose, il peut également pointer vers le backend directement :

```text
VITE_API_URL=http://localhost:8081/api
```

Ne pas pousser les mots de passe PostgreSQL ou les clés JWT réelles dans ce fichier ou dans Git.

# Option A : exécuter localement avec Docker Compose

## 4. Démarrer les services

À la racine du dépôt :

```powershell
docker compose up -d --build
```

Vérifier les conteneurs :

```powershell
docker compose ps
docker compose logs -f
```

Arrêter temporairement les logs avec `Ctrl+C`.

## 5. Accéder à Docker Compose

```text
Frontend : http://localhost:3000
Backend : http://localhost:8081
Santé backend : http://localhost:8081/api/actuator/health
```

PostgreSQL fonctionne sur le réseau Docker interne. Son volume Docker est nommé `pgdata`.

## 6. Arrêter Docker Compose

Conserver les données PostgreSQL :

```powershell
docker compose down
```

Redémarrer :

```powershell
docker compose up -d
```

Ne pas utiliser `docker compose down -v` sauf si la suppression volontaire du volume PostgreSQL est acceptée.

# Option B : exécuter avec Kubernetes

## 7. Démarrer Docker Desktop et Minikube

```powershell
docker info
minikube start
minikube status
kubectl get nodes
```

Le nœud doit avoir l’état `Ready`.

## 8. Construire les images locales

À la racine du dépôt :

```powershell
docker build -t campusflowdeops:1.1 backend
docker build -t campusflowdeops-frontend:1.1 frontend
```

Pour une nouvelle image backend :

```powershell
docker build -t campusflowdeops:1.2 backend
```

## 9. Charger les images dans Minikube

```powershell
minikube image load campusflowdeops:1.1
minikube image load campusflowdeops-frontend:1.1
```

Pour une nouvelle image backend :

```powershell
minikube image load campusflowdeops:1.2
```

## 10. Créer le namespace et le ConfigMap

```powershell
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/configmap.yaml
```

Pour activer les comptes de démonstration avec le profil `dev` :

```powershell
kubectl patch configmap campusflow-config -n campusflow --type merge `
  -p '{"data":{"SPRING_PROFILES_ACTIVE":"dev"}}'
```

## 11. Créer le Secret Kubernetes

Ne jamais créer ou pousser un vrai Secret dans Git. Créez-le seulement sur chaque machine locale :

```powershell
kubectl -n campusflow create secret generic campusflow-secret `
  --from-literal=POSTGRES_PASSWORD='admin' `
  --from-literal=DB_PASSWORD='admin' `
  --from-literal=JWT_SECRET='CampusFlow-Kubernetes-JWT-Secret-2026-AZERTY-Long-Key-64-Characters'
```

La clé JWT doit contenir au moins 32 caractères pour HS256.

Si le Secret existe déjà :

```powershell
kubectl delete secret campusflow-secret -n campusflow
```

Puis recréez-le avec la commande précédente.

## 12. Déployer PostgreSQL

```powershell
kubectl apply -f k8s/postgres.yaml
kubectl wait --namespace campusflow `
  --for=condition=Ready pod `
  -l app.kubernetes.io/name=postgres `
  --timeout=180s
```

Le fichier crée :

- un PVC `campusflow-postgres-pvc` de `2Gi`;
- un PV dynamique fourni par le provisionnement Minikube;
- un PostgreSQL unique avec la stratégie `Recreate`;
- un Service interne `campusflow-postgres` sur le port `5432`.

Les données PostgreSQL sont montées dans le conteneur sur `/var/lib/postgresql/data`.

## 13. Déployer le backend

Le manifeste doit référencer une image disponible dans Minikube :

```yaml
image: campusflowdeops:1.1
```

Appliquer :

```powershell
kubectl apply -f k8s/backend.yaml
kubectl rollout status deployment/campusflow-backend -n campusflow
```

Pour une nouvelle image :

```powershell
kubectl set image deployment/campusflow-backend `
  backend=campusflowdeops:1.2 `
  -n campusflow

kubectl rollout status deployment/campusflow-backend -n campusflow
```

Le backend comporte trois répliques.

## 14. Déployer le frontend

Le manifeste doit référencer une image disponible dans Minikube :

```yaml
image: campusflowdeops-frontend:1.1
```

Appliquer :

```powershell
kubectl apply -f k8s/frontend.yaml
kubectl rollout status deployment/campusflow-frontend -n campusflow
```

Le frontend comporte deux répliques.

## 15. Vérifier Kubernetes

```powershell
kubectl get namespace
kubectl get all -n campusflow
kubectl get pods -n campusflow
kubectl get pvc -n campusflow
kubectl get svc -n campusflow
kubectl get deployment campusflow-backend -n campusflow
```

Tous les Pods applicatifs doivent afficher `1/1` et `Running`.

Tester Actuator depuis un backend :

```powershell
kubectl exec -n campusflow deployment/campusflow-backend -- `
  curl -f http://127.0.0.1:8080/api/actuator/health
```

## 16. Exposer le frontend sur Windows

Dans un premier terminal :

```powershell
kubectl port-forward -n campusflow service/campusflow-frontend 3000:80
```

Garder ce terminal ouvert, puis ouvrir :

```text
http://localhost:3000
```

Ne pas utiliser en parallèle le serveur Vite `5173` pour vérifier l’environnement Kubernetes.

Dans un deuxième terminal :

```powershell
curl.exe -i http://localhost:3000/api/actuator/health
```

La réponse doit être :

```text
HTTP/1.1 200
{"status":"UP"}
```

## 17. Se connecter

Compte étudiant :

```text
Email : etudiant@campusflow.ma
Mot de passe : Etudiant@123
```

Autres comptes disponibles avec le profil `dev` :

```text
Personnel habilité
Email : personnel@campusflow.ma
Mot de passe : Personnel@123

Personnel simple
Email : personnel.simple@campusflow.ma
Mot de passe : PersonnelSimple@123

Gestionnaire
Email : gestionnaire@campusflow.ma
Mot de passe : Gestionnaire@123
```

Tester directement l’API :

```powershell
curl.exe -i -X POST http://localhost:3000/api/auth/login `
  -H "Content-Type: application/json" `
  --data-raw '{"email":"etudiant@campusflow.ma","password":"Etudiant@123"}'
```

Une réponse réussie contient `HTTP/1.1 200` et un champ `token`.

# Opérations Kubernetes

## 18. Vérifier les trois répliques backend

```powershell
kubectl get deployment campusflow-backend -n campusflow
kubectl get pods -n campusflow -l app.kubernetes.io/name=backend
```

Résultat attendu :

```text
READY = 3/3
AVAILABLE = 3
UP-TO-DATE = 3
```

## 19. Passer à cinq répliques

```powershell
kubectl scale deployment campusflow-backend --replicas=5 -n campusflow
kubectl get pods -n campusflow -l app.kubernetes.io/name=backend
```

## 20. Revenir à trois répliques

```powershell
kubectl scale deployment campusflow-backend --replicas=3 -n campusflow
kubectl get pods -n campusflow -l app.kubernetes.io/name=backend
```

## 21. Consulter l’historique de mise à jour

```powershell
kubectl rollout status deployment/campusflow-backend -n campusflow
kubectl rollout history deployment/campusflow-backend -n campusflow
```

## 22. Effectuer un rollback

```powershell
kubectl rollout undo deployment/campusflow-backend -n campusflow
kubectl rollout status deployment/campusflow-backend -n campusflow
kubectl rollout history deployment/campusflow-backend -n campusflow
```

# Diagnostic Kubernetes

## 23. Erreurs courantes

Commandes générales :

```powershell
kubectl get pods -n campusflow
kubectl get pods -n campusflow -o wide
kubectl get events -n campusflow --sort-by=.lastTimestamp
kubectl get endpoints -n campusflow
```

Voir les détails d’un Pod :

```powershell
kubectl describe pod <NOM_DU_POD> -n campusflow
```

Voir les logs :

```powershell
kubectl logs -n campusflow -l app.kubernetes.io/name=backend --tail=200
kubectl logs -n campusflow -l app.kubernetes.io/name=frontend --tail=100
kubectl logs -n campusflow -l app.kubernetes.io/name=postgres --tail=100
```

Voir le log précédent d’un conteneur redémarré :

```powershell
kubectl logs -n campusflow <NOM_DU_POD> --previous
```

## 24. Interprétation rapide

- `Pending` : manque de ressources, PVC non disponible ou problème de scheduling.
- `ImagePullBackOff` ou `ErrImagePull` : image absente ou mauvais nom/tag.
- `CrashLoopBackOff` : Spring Boot ou PostgreSQL démarre puis s’arrête.
- `FailedScheduling` : contrainte de nœud, capacité ou PVC.
- `0/1 Ready` : readiness probe en échec ou application non disponible.
- `Connection refused` : mauvais Service, mauvais port ou démarrage incomplet.
- `401` : identifiants incorrects ou utilisateur absent.
- `500` : vérifier les logs backend avec `kubectl logs`.

# Arrêt et nettoyage

## 25. Arrêter seulement le port-forward

Dans le terminal du port-forward :

```text
Ctrl+C
```

## 26. Arrêter temporairement les Deployments

```powershell
kubectl scale deployment campusflow-backend --replicas=0 -n campusflow
kubectl scale deployment campusflow-frontend --replicas=0 -n campusflow
kubectl scale deployment campusflow-postgres --replicas=0 -n campusflow
```

## 27. Relancer les Deployments

```powershell
kubectl scale deployment campusflow-backend --replicas=3 -n campusflow
kubectl scale deployment campusflow-frontend --replicas=2 -n campusflow
kubectl scale deployment campusflow-postgres --replicas=1 -n campusflow
```

## 28. Arrêter Minikube

```powershell
minikube stop
```

Redémarrer :

```powershell
minikube start
```

Ne pas utiliser `minikube delete` sauf si toute suppression du cluster est volontaire.

## 29. Supprimer seulement les ressources CampusFlow

```powershell
kubectl delete -f k8s/frontend.yaml
kubectl delete -f k8s/backend.yaml
kubectl delete -f k8s/postgres.yaml
kubectl delete secret campusflow-secret -n campusflow
kubectl delete configmap campusflow-config -n campusflow
```

## 30. Supprimer également les données PostgreSQL Kubernetes

Cette étape supprime le namespace, le PVC et les données Kubernetes associées :

```powershell
kubectl delete namespace campusflow
```

Ne pas utiliser cette étape pendant les tests si les données doivent être conservées.

# Notifications e-mail

Les notifications sont toujours enregistrées dans l'application (cloche et page « Notifications »).
L'envoi SMTP est désactivé par défaut. Pour l'activer dans l'environnement d'exécution, définir :

```text
MAIL_ENABLED=true
MAIL_HOST=smtp.example.org
MAIL_PORT=587
MAIL_USERNAME=...
MAIL_PASSWORD=...
MAIL_FROM=no-reply@campusflow.ma
MAIL_SMTP_AUTH=true
MAIL_SMTP_STARTTLS=true
```

Ne jamais enregistrer ces valeurs réelles dans Git. Sans configuration SMTP, ou en cas d'échec
temporaire du serveur de messagerie, les notifications restent consultables dans l'application.

# Règles Git

Ne jamais pousser :

- `frontend/.env`
- `k8s/secret.yaml`
- `k8s/secret-*.local.yaml`
- mots de passe réels;
- clés JWT réelles;
- fichiers locaux contenant des secrets.

Les fichiers protégés sont déjà adaptés dans `.gitignore`.

Vérifier avant le push :

```powershell
git status
git diff
git check-ignore -v frontend/.env
git check-ignore -v k8s/secret.yaml
```

## Pousser vers GitHub

```powershell
git add .
git status
git diff --stat
git commit -m "feat: ajouter le guide Kubernetes CampusFlow"
git push origin <NOM_DE_LA_BRANCHE>
```

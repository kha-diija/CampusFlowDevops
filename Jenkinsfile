
pipeline {
    agent any

    tools {
        maven 'maven-3.9.6'
    }

    environment {
        IMAGE_BACKEND  = 'campusflowdeops'
        IMAGE_FRONTEND = 'campusflowdeops-frontend'
        IMAGE_TAG      = "1.${BUILD_NUMBER}"
    }

    triggers {
        githubPush()
        pollSCM('H/5 * * * *')
    }

    stages {

        // 1. Récupération du code source
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        // 2. Compilation du backend
        stage('Build Backend') {
            steps {
                dir('backend') {
                    sh 'mvn -B clean package -DskipTests'
                }
            }
        }

        // 3. Tests unitaires
        stage('Test Backend') {
            steps {
                dir('backend') {
                    sh 'mvn -B test'
                }
            }
            post {
                always {
                    junit allowEmptyResults: true,
                          testResults: 'backend/target/surefire-reports/*.xml'
                }
            }
        }

        // 4. Construction des images Docker
        stage('Build Docker Images') {
            steps {
                sh '''
                    docker build \
                        -t ${IMAGE_BACKEND}:${IMAGE_TAG} \
                        -f backend/Dockerfile backend

                    docker build \
                        -t ${IMAGE_FRONTEND}:${IMAGE_TAG} \
                        -f frontend/Dockerfile frontend
                '''
            }
        }

        // 5. Push des images vers Docker Hub
        stage('Push Docker Images') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'dockerhub-credentials',
                        usernameVariable: 'DOCKER_USER',
                        passwordVariable: 'DOCKER_PASS'
                    )
                ]) {
                    sh '''
                        echo "$DOCKER_PASS" | docker login \
                            -u "$DOCKER_USER" --password-stdin

                        docker tag ${IMAGE_BACKEND}:${IMAGE_TAG} \
                            ${DOCKER_USER}/${IMAGE_BACKEND}:${IMAGE_TAG}

                        docker tag ${IMAGE_FRONTEND}:${IMAGE_TAG} \
                            ${DOCKER_USER}/${IMAGE_FRONTEND}:${IMAGE_TAG}

                        docker push ${DOCKER_USER}/${IMAGE_BACKEND}:${IMAGE_TAG}
                        docker push ${DOCKER_USER}/${IMAGE_FRONTEND}:${IMAGE_TAG}

                        docker tag ${DOCKER_USER}/${IMAGE_BACKEND}:${IMAGE_TAG} \
                            ${DOCKER_USER}/${IMAGE_BACKEND}:latest

                        docker tag ${DOCKER_USER}/${IMAGE_FRONTEND}:${IMAGE_TAG} \
                            ${DOCKER_USER}/${IMAGE_FRONTEND}:latest

                        docker push ${DOCKER_USER}/${IMAGE_BACKEND}:latest
                        docker push ${DOCKER_USER}/${IMAGE_FRONTEND}:latest

                        docker logout
                    '''
                }
            }
        }

        // 6. Déploiement sur Kubernetes
        stage('Deploy to Kubernetes') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'dockerhub-credentials',
                        usernameVariable: 'DOCKER_USER',
                        passwordVariable: 'DOCKER_PASS'
                    )
                ]) {
                    sh '''
                        echo "Application des manifests Kubernetes..."

                        kubectl apply -f k8s/

                        echo "Mise à jour du backend..."
                        kubectl set image deployment/backend \
                            backend=${DOCKER_USER}/${IMAGE_BACKEND}:${IMAGE_TAG}

                        echo "Mise à jour du frontend..."
                        kubectl set image deployment/frontend \
                            frontend=${DOCKER_USER}/${IMAGE_FRONTEND}:${IMAGE_TAG}

                        echo "Attente du déploiement..."
                        kubectl rollout status deployment/backend --timeout=180s
                        kubectl rollout status deployment/frontend --timeout=180s

                        echo "Etat des ressources Kubernetes..."
                        kubectl get deployments
                        kubectl get pods
                        kubectl get services
                    '''
                }
            }
        }
    }

    post {
        success {
            echo 'Pipeline exécuté avec succès !'
        }

        failure {
            echo 'Échec du pipeline. Vérifier les logs Jenkins.'
        }

        always {
            archiveArtifacts artifacts: 'backend/target/*.jar',
                             allowEmptyArchive: true

            sh 'docker image prune -f || true'
        }
    }
}

pipeline {
    agent any

    tools {
        maven 'maven-3.9.6'
    }

    environment {
        IMAGE_BACKEND  = 'campusflowdeops'
        IMAGE_FRONTEND = 'campusflowdeops-frontend'
        IMAGE_TAG      = "1.${BUILD_NUMBER}"
        DOCKER_USER    = 'khadijakart'
        NAMESPACE      = 'campusflow'
    }

    triggers {
        pollSCM('H/5 * * * *')
    }

    stages {

        // 1. Recuperer le code source
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        // 2. Compiler le backend
        stage('Build Backend') {
            steps {
                dir('backend') {
                    sh 'mvn -B clean package -DskipTests'
                }
            }
        }

        // 3. Executer les tests backend
        stage('Test Backend') {
            steps {
                dir('backend') {
                    sh 'mvn -B test'
                }
            }
            post {
                always {
                    junit testResults: 'backend/target/surefire-reports/*.xml',
                          allowEmptyResults: true
                }
            }
        }

        // 4. Construire les images Docker
        stage('Build Docker Images') {
            steps {
                sh '''
                    docker build -t ${IMAGE_BACKEND}:${IMAGE_TAG} \
                        -f backend/Dockerfile backend

                    docker build -t ${IMAGE_FRONTEND}:${IMAGE_TAG} \
                        -f frontend/Dockerfile frontend
                '''
            }
        }

        // 5. Publier les images sur Docker Hub
        stage('Push Docker Images') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'dockerhub-credentials',
                        usernameVariable: 'DH_USER',
                        passwordVariable: 'DH_PASSWORD'
                    )
                ]) {
                    sh '''
                        echo "$DH_PASSWORD" | docker login -u "$DH_USER" --password-stdin

                        for IMAGE in ${IMAGE_BACKEND} ${IMAGE_FRONTEND}
                        do
                            docker tag $IMAGE:${IMAGE_TAG} ${DOCKER_USER}/$IMAGE:${IMAGE_TAG}
                            docker tag $IMAGE:${IMAGE_TAG} ${DOCKER_USER}/$IMAGE:latest
                            docker push ${DOCKER_USER}/$IMAGE:${IMAGE_TAG}
                            docker push ${DOCKER_USER}/$IMAGE:latest
                        done

                        docker logout
                    '''
                }
            }
        }

        // 6. Deployer sur Kubernetes
        stage('Deploy Kubernetes') {
            steps {
                sh '''
                    kubectl apply -k k8s/

                    kubectl set image deployment/campusflow-backend \
                        "*=${DOCKER_USER}/${IMAGE_BACKEND}:${IMAGE_TAG}" \
                        -n ${NAMESPACE}

                    kubectl set image deployment/campusflow-frontend \
                        "*=${DOCKER_USER}/${IMAGE_FRONTEND}:${IMAGE_TAG}" \
                        -n ${NAMESPACE}

                    kubectl rollout status deployment/campusflow-backend \
                        -n ${NAMESPACE} --timeout=180s

                    kubectl rollout status deployment/campusflow-frontend \
                        -n ${NAMESPACE} --timeout=180s

                    kubectl get deployments,pods,services -n ${NAMESPACE}
                '''
            }
        }
    }

    post {
        success {
            echo 'Pipeline execute avec succes !'
        }

        failure {
            echo 'Echec du pipeline. Verifier la console Jenkins.'
        }

        always {
            archiveArtifacts artifacts: 'backend/target/*.jar',
                             allowEmptyArchive: true

            sh 'docker image prune -f || true'
        }
    }
}

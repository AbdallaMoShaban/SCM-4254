pipeline {
    agent any

    environment {
        ASSIGNMENT_N = '4254'
        NAMESPACE    = 'scm-4254'
        IMAGE_A      = 'scm-4254-service-a:v1'
        IMAGE_B      = 'scm-4254-service-b:v1'
        JWT_SECRET   = credentials('scm-4254-jwt-secret')
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build & Test Service B') {
            steps {
                dir('service-b') {
                    bat 'mvn clean test'
                }
            }
        }

        stage('Build & Test Service A') {
            steps {
                dir('service-a') {
                    bat 'mvn clean test'
                }
            }
        }

        stage('Build Docker Images') {
            steps {
                bat "docker build -t ${IMAGE_B} ./service-b"
                bat "docker build -t ${IMAGE_A} ./service-a"
            }
        }

        stage('Deploy to Kubernetes') {
            steps {
                bat 'kubectl apply -f k8s/namespace-secret.yaml'
                bat 'kubectl apply -f k8s/services.yaml'
                bat "kubectl rollout status deployment/service-b -n ${NAMESPACE} --timeout=90s"
                bat "kubectl rollout status deployment/service-a -n ${NAMESPACE} --timeout=90s"
            }
        }

        stage('Verify Cluster') {
            steps {
                bat "kubectl get pods,svc -n ${NAMESPACE}"
            }
        }
    }

    post {
        success {
            echo "Pipeline succeeded for Git commit: ${env.GIT_COMMIT}"
        }
        failure {
            echo "Pipeline failed! Halting deployment."
        }
    }
}
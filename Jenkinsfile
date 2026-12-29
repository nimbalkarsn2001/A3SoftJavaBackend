pipeline {
    agent any

    options {
        timestamps()
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build and Test') {
            steps {
                bat 'mvnw.cmd -B test'
            }
        }

        stage('Package') {
            steps {
                bat 'mvnw.cmd -B package -DskipTests'
            }
        }

        stage('Docker Connectivity') {
            steps {
                bat 'docker version'
                bat 'docker ps'
            }
        }

        stage('Docker Build') {
            steps {
                bat 'docker build -t a3soft-backend:%BUILD_NUMBER% -t a3soft-backend:latest .'
            }
        }
    }

    post {
        success {
            echo 'Backend CI Pipeline completed successfully.'
        }
        failure {
            echo 'Backend CI Pipeline failed. Check the console output.'
        }
        always {
            junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
            archiveArtifacts artifacts: 'target/*.jar', allowEmptyArchive: true
        }
    }
}

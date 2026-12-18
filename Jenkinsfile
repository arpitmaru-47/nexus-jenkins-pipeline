pipeline {
    agent any

    stages {

        stage('Checkout') {
            steps {
                echo 'Source code checkout successful'
            }
        }

        stage('Build') {
            steps {
                echo 'NEXUS Application Building...'
                sh 'echo Build Successful'
            }
        }

        stage('Deploy') {
            steps {
                echo 'Application deployment simulation...'
                sh 'echo Deployment Successful'
            }
        }
    }

    post {
        success {
            echo 'NEXUS CI/CD PIPELINE SUCCESS'
        }

        failure {
            echo 'NEXUS CI/CD PIPELINE FAILED'
        }
    }
}

@Library('nexus-shared') _ 

nexusPipeline(
    appName: 'NEXUS',
    appVersion: '1.0.0'
)
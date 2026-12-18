
def call(Map config = [:]) {

    def appName = config.get('appName', 'NEXUS')
    def appVersion = config.get('appVersion', '1.0.0')

    pipeline {

        agent any

        options {
            timeout(time: 20, unit: 'MINUTES')
            disableConcurrentBuilds()
            buildDiscarder(logRotator(numToKeepStr: '10'))
        }

        parameters {

            choice(
                name: 'DEPLOY_ENV',
                choices: ['none', 'development', 'staging', 'production'],
                description: 'Select target environment'
            )

            booleanParam(
                name: 'RUN_TESTS',
                defaultValue: true,
                description: 'Run automated checks'
            )
        }

        environment {
            APP_NAME = "${appName}"
            APP_VERSION = "${appVersion}"
        }

        stages {

            stage('Checkout') {
                steps {
                    checkout scm

                    echo "Application: ${env.APP_NAME}"
                    echo "Version: ${env.APP_VERSION}"
                }
            }

            stage('Validate') {
                steps {
                    sh '''
                        set -eu

                        echo "Validating repository..."

                        git rev-parse --short HEAD

                        test -f Jenkinsfile
                        test -f vars/nexusPipeline.groovy

                        echo "Repository validation passed"
                    '''
                }
            }

            stage('Build') {
                steps {
                    sh '''
                        set -eu

                        mkdir -p dist

                        printf "Application: %s\\nVersion: %s\\nBuild: %s\\nEnvironment: %s\\n" \
                        "$APP_NAME" \
                        "$APP_VERSION" \
                        "$BUILD_NUMBER" \
                        "$DEPLOY_ENV" \
                        > dist/build-info.txt

                        echo "Build completed"
                        cat dist/build-info.txt
                    '''
                }
            }

            stage('Quality Checks') {

                parallel {

                    stage('Repository Check') {
                        steps {
                            sh '''
                                test -f Jenkinsfile
                                echo "Jenkinsfile validation passed"
                            '''
                        }
                    }

                    stage('Artifact Check') {
                        steps {
                            sh '''
                                test -s dist/build-info.txt
                                echo "Artifact validation passed"
                            '''
                        }
                    }
                }
            }

            stage('Automated Tests') {
                when {
                    expression { params.RUN_TESTS }
                }

                steps {
                    sh '''
                        set -eu
                        test -s dist/build-info.txt
                        grep -q "Application:" dist/build-info.txt
                        echo "Automated tests passed"
                    '''
                }
            }

            stage('Package') {
                steps {
                    archiveArtifacts(
                        artifacts: 'dist/**',
                        fingerprint: true
                    )

                    echo "Build artifacts archived"
                }
            }

            stage('Deployment Simulation') {
                when {
                    expression { params.DEPLOY_ENV != 'none' }
                }

                steps {
                    echo "Application: ${env.APP_NAME}"
                    echo "Target: ${params.DEPLOY_ENV}"
                    echo "Deployment simulation completed"
                }
            }

            stage('Production Approval') {
                when {
                    expression {
                        params.DEPLOY_ENV == 'production'
                    }
                }

                steps {
                    timeout(time: 2, unit: 'MINUTES') {
                        input(
                            message: 'Approve simulated production release?',
                            ok: 'Approve Release'
                        )
                    }

                    echo "Production release approved"
                }
            }
        }

        post {

            success {
                echo 'NEXUS PIPELINE: SUCCESS'
            }

            failure {
                echo 'NEXUS PIPELINE: FAILURE'
            }

            aborted {
                echo 'NEXUS PIPELINE: ABORTED'
            }

            always {
                echo "Job: ${env.JOB_NAME}"
                echo "Build: ${env.BUILD_NUMBER}"
                echo "Result: ${currentBuild.currentResult}"
            }
        }
    }
}

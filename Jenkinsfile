@Library('Commons') _

def scmVars

pipeline{
    agent {
        node {
            label 'gcp-u20-sod-16-n2'
        }
    }

    
    stages{
        stage("Process Environment"){
            steps{
  				
              script {
                scmVars = checkout(scm)
              }
                   
              getVaultGCPServiceAccount('abm-build-prod', 'jenkins-ssp@abm-build-prod.iam.gserviceaccount.com', 'vault-abm-build-prod-token', "${env.WORKSPACE}/pubserver-server/keyfile.json")

                
		        }
                
            
        }
        stage("gradle Build"){
            
            steps{                
                script {
                  GIT_COMMIT = scmVars.GIT_COMMIT
                  gitBranch = scmVars.GIT_BRANCH
                  GIT_BRANCH = gitBranch.substring(gitBranch.lastIndexOf('/') + 1, gitBranch.length())
                  PUBLISHER_SERVER_IMAGE="gcr.io/abm-build-prod/ads-pubserver-svc/" + GIT_BRANCH
                }
                sh "./gradlew jib -PPUBLISHER_SERVER_IMAGE=${PUBLISHER_SERVER_IMAGE} -Djib.to.tags='commit-${GIT_COMMIT}','commit-${GIT_COMMIT}-quality-non-prod'"
                sh "rm -rf ${env.WORKSPACE}/pubserver-server/keyfile.json"
            }
        }
        
    }
     post {
        always {
            sh "rm -rf ${env.WORKSPACE}/pubserver-server/keyfile.json"
            deleteDir() /* clean up our workspace */
        }
    }
}




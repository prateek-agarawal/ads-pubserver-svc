@Library('Commons') _

def scmVars

pipeline{
    agent {
        node {
            label 'linux'
        }
    }

    
    stages{
        stage("Process Environment"){
            steps{
  				
              script {
                scmVars = checkout(scm)
              }
                   
              getVaultGCPServiceAccount('abm-build-dev', 'jenkins-ssp@abm-build-dev.iam.gserviceaccount.com', 'vault-abm-build-dev-token', "${env.WORKSPACE}/beacon-server/keyfile.json")

                
		        }
                
            
        }
        stage("gradle Build"){
            
            steps{                
                script {
                  GIT_COMMIT = scmVars.GIT_COMMIT
                  gitBranch = scmVars.GIT_BRANCH
                  GIT_BRANCH = gitBranch.substring(gitBranch.lastIndexOf('/') + 1, gitBranch.length())
                  BEACON_SERVER_IMAGE="gcr.io/abm-build-prod/ads-beacon-server/" + GIT_BRANCH
                }
                sh "./gradlew jib -PBEACON_SERVER_IMAGE=${BEACON_SERVER_IMAGE} -Djib.to.tags='commit-${GIT_COMMIT}','commit-${GIT_COMMIT}-quality-non-prod'"
                sh "rm -rf ${env.WORKSPACE}/beacon-server/keyfile.json"
            }
        }
        
    }
     post {
        always {
            sh "rm -rf ${env.WORKSPACE}/beacon-server/keyfile.json"
            deleteDir() /* clean up our workspace */
        }
    }
}




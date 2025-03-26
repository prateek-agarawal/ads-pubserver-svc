@Library(['abm-commons', 'Commons']) _
 javaServiceGithubFlowPipelineK8(
   publishMode: 'snapshot',
   disableSonar: false,
   excludeJavadoc: true,
   logLevel: 'INFO',
   projectKey: 'pubserver_svc_pflight',
   gcpProject: 'abm-build-prod',
   gcpKeyFileLocation: 'pubserver-server/keyfile.json',
   gcpServiceAccount: 'jenkins-ssp@abm-build-prod.iam.gserviceaccount.com',
   vaultTokenCredentialId: 'vault-abm-build-prod-token',
   artifactRegistryProject: 'abm-build-prod',
   javaVersion: '21',
   gradleCachePvcPrefix: 'ads-pubserver-svc',
 )

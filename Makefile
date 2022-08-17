USER ?= $(shell whoami)
SHA ?= $(shell git log -1 --pretty=format:%h)

build:
	./gradlew jibDockerBuild -Djib.to.tags='commit-$(SHA)-local-$(USER)'

build_and_push:
	./gradlew jib -Djib.to.tags='commit-$(SHA)-local-$(USER)'

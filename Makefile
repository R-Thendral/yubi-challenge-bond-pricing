.PHONY: run test docker
run:
	mvn -B -q package
	java -jar target/bond-pricing-0.1.0.jar
test:
	mvn -B test
docker:
	docker build -t bond-pricing . && docker run --rm bond-pricing

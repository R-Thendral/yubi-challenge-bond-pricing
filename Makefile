.PHONY: run test docker bench
jar=target/bond-pricing-0.1.0.jar
run:
	mvn -B -q package
	java -jar $(jar) all
test:
	mvn -B test
bench:
	mvn -B -q package -DskipTests
	java -jar $(jar) bench 200000
docker:
	docker build -t bond-pricing . && docker run --rm bond-pricing

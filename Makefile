all: bin compile_src compile_tests

bin:
	mkdir -p bin

compile_src: bin
	javac -d bin -cp "lib/*" src/*.java

compile_tests: compile_src
	javac -d bin -cp "bin:lib/*" test/*.java

run: compile_src
	java -cp "bin:lib/*" DNSServer

test: compile_tests
	java -cp "bin:lib/*" org.junit.runner.JUnitCore DNSHeaderTest

clean:
	rm -rf bin

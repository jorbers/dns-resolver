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
	java -cp "bin:lib/*" org.junit.runner.JUnitCore \
	  $(shell find bin -name '*Test.class' | sed 's|bin/||;s|\.class||')

clean:
	rm -rf bin

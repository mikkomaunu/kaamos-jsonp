# Kaamos JSONP - Jakarta JSON Processing Implementation

Kaamos JSONP is JSON Processing (JSON-P) API implementation.

- it must fully follow specification.
- TCK tests will be used to verify compliance with the specification.
- The project uses a multi-module Maven structure with a parent POM.

## Java development instructions
- Read Javadoc from the API before implementing any functionality.
- Refer to TCK sources if confused about failing test
- Do not implement equals and hashcode when specification and TCK do not require it.
- Make small change and after that run TCK tests to verify that you are on the right track. Do not make big changes and then run TCK tests, it is harder to identify what is causing the failure.
- `mvn clean install -Drun.specs=true -Psetup-tck` also fetches specification and tck. Fetching these one time is enough. 


## Developments cycle
1. Build: `mvn -f impl/pom.xml clean install` 
2. Run TCK tests: `mvn -f tck/pom.xml verify`
3. Interpret TCK results and identify failing test.
4. Suggest which test to fix.
5. Fix or implement missing functionality, pay attention to specification. Refer to the source code of the failing test to better understand why it is failing.
6. Build
7. Validate by running tck tests again.

## Project Structure Summary
kaamos-jsonp/
├── pom.xml                          # Parent Maven build configuration (multi-module)
├── impl/                           # Implementation 
│   ├── pom.xml
│   ├── analyze_junit.sh
│   └── src/
│       ├── main/
│       │   ├── java/org/maunu/kaamos/jsonp/   # Main implementation classes
│       │   └── resources/META-INF/      # SPI configuration
│       └── test/                        # Test classes
│           └── java/
├── jmh-benchmarks/                 # JMH benchmarks 
│   ├── pom.xml
│   └── src/
│       └── main/
│           └── java/org/maunu/kaamos/jsonp/
├── tck/                            # TCK tests module
│   └── pom.xml
├── specs/                          # Specifications module
│   └── target/extracted-sources/   # Extracted Jakarta JSON API sources

## JSON-P Specification
To better understand JSON-P, please refer to specs module
You should never modify these specifications, as they are the authoritative sources for the API.

## TCK tests
Always build kaamos-jsonp first with 'mvn clean install'. Most of the time it is enough to run API tests only. All TCK tests take quite a while and it is not necessary to run them all the time. When you are developing a specific feature, it is enough to run API tests only.

### Run all TCK tests
To fully test Kaamos JSONP implementation against the official TCK execute following. 
Full set should be executed only when explicitly requested.
```bash
 mvn -f tck/target/jsonp-tck/bin/pom.xml clean verify -Djsonp-impl.groupId=org.maunu.kaamos.jsonp -Djsonp-impl.artifactId=kaamos-jsonp  -Djsonp-impl.version=1.0.0-SNAPSHOT -Djimage.dir=.tmp
 ```

### Run only API tests
```bash
mvn -f tck/target/jsonp-tck/bin/pom.xml clean verify -Djsonp-impl.groupId=org.maunu.kaamos.jsonp -Djsonp-impl.artifactId=kaamos-jsonp  -Djsonp-impl.version=1.0.0-SNAPSHOT -Dtest=ee.jakarta.tck.jsonp.api.** 
```

### TCK test results
 - maven output
 - tck/target/jsonp-tck/bin/tck-tests/target/surefire-reports/*
 - tck/target/jsonp-tck/bin/tck-tests-pluggability/target/surefire-reports/*
 - INFO and WARNING LEVEL logs from TCK before assertions are significant. Those must be consulted.

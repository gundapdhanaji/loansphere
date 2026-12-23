# Verification results

Executed with OpenJDK 21 using the dependency-free production calculation/simulation classes and the three verification test bodies (without their JUnit annotation/wrapper in a temporary directory): 16 daily simulation checks, 8 payment math checks, 13 lender/broker allocation checks, all passed. Java compiler syntax parsing checked 125 main/test files. TypeScript transpilation syntax checks passed on 30 files; 76 relative imports and referenced component templates/styles were checked for existence. These are not full dependency-resolved builds.

Maven is not installed in the execution environment, the npm cache did not contain the required dependencies, and a configured PostgreSQL-backed running application was unavailable. Accordingly the JUnit/Mockito tests, Java HTTP smoke test, Spring Boot compilation and startup, Angular template/type checking and browser integration were not executed. Run the commands in README on your machine. No live bank transfers were made.
PASS next-day advances once
PASS nightly job order
PASS separate payout counts
PASS stale date rejected
PASS zero day rejected
PASS negative day rejected
PASS every intermediate day processed
PASS no fee on final grace day (shared eligibility rule)
PASS fee on first post-grace date (shared eligibility rule)
PASS same-date rerun does not advance or duplicate mock fee
PASS failed nightly step propagates
PASS failure stops before payouts
PASS failed job leaves date visible
PASS next day blocked until retry
PASS retry same date clears blocker
PASS unsafe clock reset rejected
8 payment math checks passed
PASS principal A
PASS principal B
PASS interest A
PASS interest B
PASS broker skim
PASS broker late fee
PASS lender A late fee
PASS lender B late fee
PASS conservation
PASS no contract means no broker skim
PASS no contract means no lender late share
PASS one cent conserved
PASS invalid share rejected

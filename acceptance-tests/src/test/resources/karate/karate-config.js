/** Configures deterministic local API tests; credentials are generated in memory by the runner. */
function fn() {
  karate.configure('connectTimeout', 5000);
  karate.configure('readTimeout', 10000);
  return {
    experienceUrl: karate.properties['experienceUrl'],
    supportUrl: karate.properties['supportUrl'],
    username: karate.properties['username'],
    password: karate.properties['password'],
    otherActorToken: karate.properties['otherActorToken'],
    wrongAudienceToken: karate.properties['wrongAudienceToken']
  };
}
